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

	/** cls_BatchNumber.pbl_int_CheckBatchExistence: B_STATUS 1 = valid (0), batch not found (2027), else inactive (2028) */
	public static int batchCheck(int batchId) {
		int status = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_STATUS", "B_ID", batchId);
		if (1 == status)
			return 0;
		if (-1 == status) // sic: Compiere compared with -1, but "no row" is -2, so a missing batch gives 2028 too
			return 2027;
		return 2028;
	}

	/**
	 * cls_BatchNumber.pbl_int_MatchConnectionTypeWithBatch_batch: batch type 1 (general) needs connection type 1 (2143), batch type 3
	 * needs connection type 1 or 2 (2145). The batch parameters of Compiere are unused.
	 */
	public static int matchConnectionTypeWithBatch(int batchId, int connectionType) {
		int batchType = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_TYPE", "B_ID", batchId);
		if (batchType == 1 && connectionType != 1)
			return 2143;
		if (batchType == 3 && (connectionType != 1 && connectionType != 2))
			return 2145;
		return 0;
	}

	/** cls_OperationUnit.pbl_int_CheckOUExistence: OU_STATUS 1 = valid (0), not found (2029), else inactive (2030) */
	public static int ouCheck(int ouId) {
		int status = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_OPERATIONUNITS", "OU_STATUS", "OU_ID", ouId);
		if (1 == status)
			return 0;
		if (-1 == status) // sic, as batchCheck
			return 2029;
		return 2030;
	}

	/** cls_ReferenceNumber.pbl_int_IsReferenceNoActiveInMasterData: the reference no belongs to a customer (2040) or is an old one (2194) */
	public static int refNoActiveInMasterData(int bId, int ouId, int consumerNo) {
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow("select cust_status from tbl_md_customers where cust_b_id_ref=" + bId + " AND cust_ou_id_ref="
				+ ouId + " AND cust_consumerno=" + consumerNo) != null)
			return 2040;
		String ref = "lpad(" + bId + ",2,0)||'-'|| " + ouId + " ||'-'||lpad(" + consumerNo + ",7,0)";
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow("select " + ref + ",CUST_OLD_REFNO from tbl_md_customers "
				+ " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref where " + ref + "= CUST_OLD_REFNO ") != null)
			return 2194;
		return 0;
	}

	/**
	 * cls_ReferenceNumber.pbl_int_IsReferenceNoActiveInFormData (exceptDocId = 0) / pbl_int_IsRefNoActiveInFormData_ForEdit
	 * (exceptDocId = the edited document): the reference no is used by an open Connection Activation / Correction of Reference No /
	 * Change of Tariff/Load of this billing cycle: Submitted (2125), Approved and not posted (2126), Editing Allowed (2127).
	 */
	public static int refNoActiveInFormData(int bId, int ouId, int consumerNo, int exceptDocId) {
		String sql = "SELECT DOC_DOCS_ID_REF FROM TBL_DOC_INDEX "
				+ " INNER JOIN TBL_CUSTOMER ON UCUST_DOC_ID_REF = DOC_ID AND UCUST_VERSION = DOC_CURRENTVERSION "
				+ " WHERE DOC_DOCT_ID_REF IN (3,10,12) AND DOC_DOCS_ID_REF IN (7,18,10) AND DOC_ISPOSTED = 0 "
				+ " AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
				+ " AND UCUST_B_ID_REF = ? AND UCUST_OU_ID_REF = ? AND UCUST_CONSUMERNO = ?" + (exceptDocId > 0 ? " AND doc_id != ?" : "");
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int editingAllowed = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Editing Allowed");
		int approved = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Approved");
		java.sql.PreparedStatement ps = null;
		java.sql.ResultSet rs = null;
		try {
			ps = org.compiere.util.DB.prepareStatement(sql, null);
			ps.setInt(1, bId);
			ps.setInt(2, ouId);
			ps.setInt(3, consumerNo);
			if (exceptDocId > 0)
				ps.setInt(4, exceptDocId);
			rs = ps.executeQuery();
			while (rs.next()) {
				int status = rs.getInt(1);
				if (status == submitted)
					return 2125;
				if (status == approved)
					return 2126;
				if (status == editingAllowed)
					return 2127;
			}
			return 0;
		} catch (Exception e) {
			return 2000;
		} finally {
			org.compiere.util.DB.close(rs, ps);
		}
	}

	/** cls_ReferenceNo_Parser.pbl_str_getRefNo_FromIDs(1, ...): "BB-OOOOO-CCCCCCC" from batch / OU ids (codes looked up, zero padded) */
	public static String refNoFromIds(int bId, int ouId, int consumerNo) {
		int bNo = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_md_batches", "b_no", "b_id", bId);
		int ouCode = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_md_operationunits", "ou_code", "ou_id", ouId);
		return (bNo < 10 ? "0" + bNo : "" + bNo) + "-" + pad(ouCode, 5) + "-" + pad(consumerNo, 7);
	}

	/** Compiere's padding: zeros in front up to the length (a negative number keeps the zeros of its length class, as in Compiere) */
	private static String pad(int n, int len) {
		String s = "" + n;
		StringBuilder z = new StringBuilder();
		long limit = 10;
		for (int i = 1; i < len; i++, limit *= 10)
			if (n < limit)
				z.append('0');
		return z + s;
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
