package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.s3l.S3lConfiguration;
import com.s8.core.web.helium.s3l.S3lConnection;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;


/**
 * <h1>StdS3lClient</h1>
 * <p>
 * Client-side S3L layer (symmetric-key secured link). Wraps a transport client
 * and inserts an {@link StdS3lConnection} between each transport connection
 * and the handler of the layer above.
 * </p>
 * <p>
 * Supports both the legacy primary-connection mode and the multi-connection
 * mode of {@link HeClient} (see {@link #connect(String, int, HeEndpointHandler)}).
 * </p>
 */
public abstract class StdS3lClient implements HeClient {


	private final HeClient rxClient;

	private S3lConfiguration s3lProperties;

	private SecretKey initialSecretKey;

	private HeEndpointHandler handler;


	/**
	 * <p>
	 * Create the S3L client over a transport client. The initial secret key is
	 * derived from {@code configuration.s3lLayer}.
	 * </p>
	 *
	 * @param rxClient      the transport client
	 * @param configuration the web configuration carrying the S3L settings
	 * @throws HeException if the initial key cannot be built
	 */
	public StdS3lClient(HeClient rxClient, HeWebConfiguration configuration) throws HeException {
		super();

		this.rxClient = rxClient;

		s3lProperties = configuration.s3lLayer;

		byte[] keyBytes = configuration.s3lLayer.getInitialSecretKey().getBytes(StandardCharsets.US_ASCII);
		try {
			initialSecretKey = CypherUtilities.fromKeyBytes(keyBytes);
		} catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdS3lClient.class, null, "Failed to initialize Standard S3L Client", LOG.format(e));
			throw new HeException("Failed to initialize Standard S3L Server due to: "+e.getMessage());
		}

		/* legacy primary connection */
		rxClient.bindHandler(rxConnection -> createS3lConnection(rxConnection, handler));
	}


	/**
	 * Build the S3L connection over a transport connection and bind it to the
	 * handler produced by {@code upperHandler}.
	 *
	 * @param rxConnection the transport connection
	 * @param upperHandler the factory of the connection handler of the layer
	 *                     above (receives the S3L connection)
	 * @return the S3L connection
	 * @throws HeException if the upper layer fails to create its handler
	 */
	private StdS3lConnection createS3lConnection(HeConnection rxConnection, HeEndpointHandler upperHandler) throws HeException {
		if(upperHandler == null) {
			throw new HeException("[StdS3lClient] No handler bound");
		}
		StdS3lConnection s3lConnection = new StdS3lConnection(rxConnection);
		s3lConnection.setHandler(upperHandler.createConnectionHandler(s3lConnection));
		s3lConnection.initialize(initialSecretKey);
		return s3lConnection;
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: declare the handler of the primary connection.
	 * </p>
	 */
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	public S3lConfiguration getConfiguration() {
		return s3lProperties;
	}


	/**
	 * <p>
	 * Open a new secured connection (see {@link HeClient#connect}).
	 * </p>
	 *
	 * @return the S3L connection
	 * @throws HeException 
	 */
	@Override
	public HeConnection connect(String host, int port, HeEndpointHandler upperHandler) throws IOException, HeException {
		StdS3lConnection[] capture = new StdS3lConnection[1];
		rxClient.connect(host, port, rxConnection -> {
			StdS3lConnection s3lConnection = createS3lConnection(rxConnection, upperHandler);
			capture[0] = s3lConnection;
			return s3lConnection;
		});
		return capture[0];
	}


	@Override
	public void start() throws Exception {
		rxClient.start();
		startS3l();
	}


	public void startS3l() throws Exception {
		// start lower level
	}


	/**
	 *
	 * @param connection
	 * @return
	 */
	public abstract HeConnectionHandler createS3lHandler(S3lConnection connection);

}
