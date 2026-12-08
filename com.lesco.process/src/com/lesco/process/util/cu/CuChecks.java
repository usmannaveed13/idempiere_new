package com.lesco.process.util.cu;

/**
 * Small Customer Updates field checks, ported unchanged from Compiere (E:\lesco):
 * <ul>
 * <li>{@link #nicCheck(String)} = cls_NICNumber.pbl_int_PerformCheck</li>
 * <li>{@link #feederCheck(int, int)} = cls_Feeder.pbl_int_CheckFeederExistence (+ pbl_int_CheckFeederSubDiv)</li>
 * <li>{@link #transformerCheck(int)} = cls_Transformer.pbl_int_CheckTransformerExistence</li>
 * <li>{@link RefNo} = cls_ReferenceNo_Parser.pbl_int_ParseIDs</li>
 * </ul>
 * Each returns 0 when valid, else the Customer Updates error code (see com.lesco.process.process.cm.ErrorDescription).
 */
public final class CuChecks {

	private CuChecks() {
	}

	/** cls_NICNumber: must be DDDDD-DDDDDDD-D (2008 empty, 2009 length, 2010 dashes, 2011 digits) */
	public static int nicCheck(String nic) {
		if (null == nic || nic.trim().equals(""))
			return 2008;
		nic = nic.trim();
		if (nic.length() != 15)
			return 2009;
		try {
			Integer.parseInt(nic.substring(0, 5));
			Integer.parseInt(nic.substring(6, 13));
			Integer.parseInt(nic.substring(14, 15));
			if (nic.charAt(5) == '-' && nic.charAt(13) == '-')
				return 0;
			return 2010;
		} catch (Exception ex) {
			return 2011;
		}
	}

	/** cls_Feeder: feeder found (2068), active F_STATUS = 1 (2085), same sub-division as the customer (2326) */
	public static int feederCheck(int feederId, int ouId) {
		int status = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_FEEDERS", "F_STATUS", "F_ID", feederId);
		if (1 == status) {
			int subDiv = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_FEEDERS", "F_OU_ID_REF", "F_ID", feederId);
			return ouId == subDiv ? 0 : 2326;
		}
		if (-2 == status)
			return 2068;
		return 2085;
	}

	/** cls_Transformer: transformer found in TBL_MD_DISTTRANSFORMERS (2047) */
	public static int transformerCheck(int transformerId) {
		return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_DISTTRANSFORMERS", "DT_ID", transformerId) ? 0 : 2047;
	}

	/** cls_ReferenceNo_Parser: "batch-ou-consumer" split on "-" */
	public static final class RefNo {
		public int m_int_BID;
		public int m_int_OUID;
		public int m_int_ConsumerNo;
		private final String m_str_RefNo;

		public RefNo(String refNo) {
			m_str_RefNo = refNo;
		}

		/**
		 * was pbl_int_ParseIDs: 0 = valid; 1 empty, 2 batch missing, 3 batch not a number, 4 OU missing, 5 OU not a number, 6 consumer
		 * missing, 7 consumer not a number / negative, 8 consumer zero
		 */
		public int pbl_int_ParseIDs(int refNoType) {
			if (null == m_str_RefNo || m_str_RefNo.trim().equals("") || m_str_RefNo.trim().equals("--"))
				return 1;
			String[] parts = m_str_RefNo.split("-", 0);
			if (parts.length < 1 || parts[0].trim().equals(""))
				return 2;
			try {
				m_int_BID = Integer.parseInt(parts[0]);
			} catch (Exception ex) {
				return 3;
			}
			if (parts.length < 2 || parts[1].trim().equals(""))
				return 4;
			try {
				m_int_OUID = Integer.parseInt(parts[1]);
			} catch (Exception ex) {
				return 5;
			}
			if (parts.length < 3 || parts[2].trim().equals(""))
				return 6;
			try {
				m_int_ConsumerNo = Integer.parseInt(parts[2]);
			} catch (Exception ex) {
				return 7;
			}
			if (m_int_ConsumerNo < 0)
				return 7;
			if (m_int_ConsumerNo == 0)
				return 8;
			return 0;
		}
	}
}
