package com.s8.core.web.helium.http2.v2.arch.settings;

import com.s8.core.web.helium.http2.v2.H2ByteUtilities;

public class Http2SettingsEntry {


		/**
		 * /!\ Implementation restriction on the norm: only support 15-bits int rather
		 * than uint16 as specified. Since settings code do not exceed 8-bits
		 * capabilities, not a problem.
		 */
		public short code;

		/**
		 * /!\ Implementation restriction on the norm: only support 31-bits int rather
		 * than uint32 as specified. Since settings values tends do not exceed 16-bits
		 * capabilities, not seen as a problem.
		 */
		public int value;

		public Http2SettingsEntry() {
		}

		public Http2SettingsEntry(short code, int value) {
			super();
			this.code = code;
			this.value = value;
		}

		public Http2SettingsEntry(int code, int value) {
			super();
			this.code = (short) code;
			this.value = value;
		}

		public void parse(byte[] bytes, int offset) {
			code = H2ByteUtilities.getUInt15(bytes, offset);
			value = H2ByteUtilities.getUInt31(bytes, offset + 2);
		}

		public void compose(byte[] bytes, int offset) {
			H2ByteUtilities.setUInt15(code, bytes, offset);
			H2ByteUtilities.setUInt31(value, bytes, offset + 2);
		}

	
}
