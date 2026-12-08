package com.lesco.process.util.cu;

import java.util.Map;

import com.lesco.process.process.cm.pbl_cls_Document;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CustomerUpdatesDocument</code> (E:\lesco): Reject and Allow Edit of a Customer
 * Updates document. Only a Submitted document can be changed; status / action ids are read by name from TBL_DOC_STATUS /
 * TBL_DOC_ACTIONS as in Compiere. The statements are added to the caller's transaction.
 */
public final class pbl_cls_CustomerUpdatesDocument {

	private pbl_cls_CustomerUpdatesDocument() {
	}

	/** was pbl_stc_bln_RejectCUFromDOCID */
	public static boolean pbl_stc_bln_RejectCUFromDOCID(pbl_cls_Document doc, int docId) {
		return change(doc, docId, "Rejected", "Reject");
	}

	/** was pbl_stc_bln_AllowEditCUFromDOCID */
	public static boolean pbl_stc_bln_AllowEditCUFromDOCID(pbl_cls_Document doc, int docId) {
		return change(doc, docId, "Editing Allowed", "Allow Edit");
	}

	private static boolean change(pbl_cls_Document doc, int docId, String newStatusName, String actionName) {
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
		int newStatus = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", newStatusName);
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int action = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", actionName);
		if (row == null)
			return false; // Document Not Found against given Doc_ID
		int docsId = pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF");
		int ouId = pbl_cls_DBChecks.getInt(row, "DOC_OU_ID_REF");
		int version = pbl_cls_DBChecks.getInt(row, "DOC_CURRENTVERSION");
		int usrId = pbl_cls_DBChecks.getInt(row, "DOC_USR_ID_REF");
		if (docsId != submitted)
			return false; // the action is allowed only for Submitted updates

		String update = "update tbl_doc_index set doc_docs_id_ref=" + newStatus + ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id=" + docId;
		String history = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + docId + ",sysdate," + usrId + "," + ouId + "," + version
				+ ",' '," + newStatus + "," + action + ")";
		boolean ok = doc.pbl_bln_AddToTransaction(update);
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(history);
		return ok;
	}
}
