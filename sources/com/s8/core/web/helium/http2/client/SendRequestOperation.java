package com.s8.core.web.helium.http2.client;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.OutboundOperation;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_CONTINUATION;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_DATA;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_HEADERS;
import com.s8.core.web.helium.http2.std.out.hpack.HPACK_Encoder;
import com.s8.core.web.helium.http2.std.out.response.Http2ResponseHeader;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;


/**
 * <h1>SendRequestOperation</h1>
 * <p>
 * Composite outbound operation turning an {@link Http2ClientRequest} into
 * frames. It is the client-side counterpart of the shared
 * {@code ProcessResponse}: when processed by the outbound (ENDPOINT OPERATED,
 * in queue order), it encodes the headers with the connection's HPACK encoder
 * and pushes the resulting frames on the outbound queue, then returns
 * {@code MOVE_NEXT} so the outbound immediately starts emitting them.
 * </p>
 *
 * <h2>Frames emitted (RFC 7540 §6.2, §6.10, §6.1, §8.1)</h2>
 * <ul>
 * <li>one HEADERS frame; END_HEADERS set when the header block fits in one
 * frame, END_STREAM set when the request carries no body;</li>
 * <li>zero or more CONTINUATION frames, the last one with END_HEADERS;</li>
 * <li>when a body is present, DATA frames cut to the peer's
 * {@code SETTINGS_MAX_FRAME_SIZE} (minus a safety margin), the last one with
 * END_STREAM.</li>
 * </ul>
 *
 * <h2>Why encoding happens inside {@code process}</h2>
 * <p>
 * HPACK is stateful: the dynamic table must be updated in the exact order the
 * header blocks are sent. Encoding at queue time (on the caller thread) would
 * race with other requests; encoding in {@code process}, on the outbound
 * thread and in queue order, is correct by construction.
 * </p>
 *
 * <h2>Header block contiguity</h2>
 * <p>
 * CONTINUATION frames must immediately follow their HEADERS frame. Since this
 * operation pushes all its frames in one go, and other composite operations
 * only expand when processed, blocks of different streams never interleave.
 * </p>
 *
 * @author pc
 */
public class SendRequestOperation extends OutboundOperation {


	/**
	 * Capacity of one encoded header block fragment; blocks are split when they
	 * exceed half of it so that one more header always fits.
	 */
	public final static int HEADERS_BLOCK_CAPACITY = 16384;

	/**
	 * Safety margin subtracted from the peer's max frame size when cutting DATA
	 * payloads (same policy as the shared {@code ProcessResponse}).
	 */
	public final static int DATA_FRAME_MARGIN = 256;


	private final Http2ClientStream stream;

	private final Http2ClientRequest request;


	/**
	 * @param outbound the connection outbound
	 * @param stream   the stream carrying the request
	 * @param request  the request to send
	 */
	public SendRequestOperation(Http2Outbound outbound, Http2ClientStream stream, Http2ClientRequest request) {
		super(outbound);
		this.stream = stream;
		this.request = request;
	}


	/**
	 * ENDPOINT OPERATED. Encode and push the frames (see class documentation).
	 *
	 * @param buffer unused (this operation writes nothing itself)
	 * @return {@code MOVE_NEXT}, or {@code THROW_ERROR | COMPRESSION_ERROR} if
	 *         a header cannot be encoded
	 */
	@Override
	public int process(ByteBuffer buffer) {
		int streamIdentifier = stream.getIdentifier();
		boolean isVerbose = outbound.isVerbose();
		HPACK_Encoder encoder = outbound.encoder;

		/* <headers> */
		List<HPACK_Data> blocks = new ArrayList<>();
		HPACK_Data block = new HPACK_Data(new byte[HEADERS_BLOCK_CAPACITY]);
		for(Http2ResponseHeader header : request.getHeaders()) {
			if(header == null) { continue; }
			if(isVerbose) {
				System.out.println("[SendRequestOperation] stream-id=" + streamIdentifier + " > " + header);
				LOG.record(DEBUG, SendRequestOperation.class, null, "SendRequestOperation", "stream-id=" + streamIdentifier + " > " + header);
			}
			try {
				encoder.encode(block, header);
			}
			catch (IOException e) {
				e.printStackTrace();
				LOG.record(EXCEPTION, SendRequestOperation.class, null, "SendRequestOperation", "Failed to encode header", LOG.format(e));
				return THROW_ERROR | (HTTP2_Error.COMPRESSION_ERROR << 8);
			}
			if(block.getIndex() >= HEADERS_BLOCK_CAPACITY / 2) {
				blocks.add(block);
				block = new HPACK_Data(new byte[HEADERS_BLOCK_CAPACITY]);
			}
		}
		if(block.getIndex() > 0 || blocks.isEmpty()) { blocks.add(block); }

		boolean hasBody = request.hasBody();
		int nBlocks = blocks.size();
		for(int i = 0; i < nBlocks; i++) {
			boolean isLast = (i == nBlocks - 1);
			if(i == 0) {
				SendFrame_HEADERS frame = new SendFrame_HEADERS(outbound, streamIdentifier, blocks.get(i));
				frame.isEndOfHeaders = isLast;
				frame.isEndOfStream = !hasBody;
				outbound.pushOp(frame);
			}
			else {
				outbound.pushOp(new SendFrame_CONTINUATION(outbound, streamIdentifier, blocks.get(i), isLast));
			}
		}
		/* </headers> */

		/* <body> */
		if(hasBody) {
			int maxPayload = Math.max(1024, outbound.settings.getMaxFrameSize() - DATA_FRAME_MARGIN);
			LinkedBytes fragment = request.getBody().recut(maxPayload);
			while(fragment != null) {
				boolean isEndOfStream = (fragment.next == null);
				outbound.pushOp(new SendFrame_DATA(outbound, streamIdentifier, fragment, isEndOfStream));
				fragment = fragment.next;
			}
		}
		/* </body> */

		return MOVE_NEXT;
	}
}
