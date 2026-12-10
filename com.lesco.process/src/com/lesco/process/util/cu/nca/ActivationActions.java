package com.lesco.process.util.cu.nca;

import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of the Connection Activation buttons of Compiere <code>org.compiere.lesco.CUStateManager</code> (E:\lesco), window 1000287 "New
 * Connection Activation" (and its read-only copy 1000309 for View Details), tab Buttons (table newactivation, Record_ID =
 * NEWACTIVATION_ID):
 * <ul>
 * <li>1000220 Reject (doIt line 303, pbl_bln_rejectActFromConnActivation line 658): Submitted -&gt; Rejected + history, window rows
 * deleted</li>
 * <li>1000223 Allow Edit (doIt line 321, pbl_bln_AllowEditActFromConnActivation line 547): Submitted -&gt; Editing Allowed + history,
 * window rows deleted</li>
 * <li>1000263 Approve (doIt line 339, pbl_bln_ApproveActFromConnActivation line 413): reference no check, Submitted only, then
 * pbl_cls_ConnectionActivationDocument.pbl_bln_ApproveActivation; the window rows are kept (the delete is commented out in Compiere)</li>
 * </ul>
 * Each method: returns the success message after BillInstalmentWindow.closeAfterSubmit (Compiere pi.setCloseWindow()), throws
 * AdempiereException with Compiere's message otherwise; always pbl_cls_Document.pbl_stc_vid_closeOpen() at the end.
 * <p>
 * Intended differences: a failed Approve shows "Could not be Approved" plus the document's AproveError (Compiere overwrote the
 * AproveError, e.g. the billing lock text, with "Could not be Approved"); the open ResultSets are read with pbl_stc_map_firstRow.
 * Kept as in Compiere: Reject / Allow Edit use the result of the window delete only (a failed status update / history insert is not seen
 * and the delete is still committed); the history user of Reject / Allow Edit is the document's DOC_USR_ID_REF.
 */
public final class ActivationActions {

	public static final int PROCESS_REJECT = 1000220;
	public static final int PROCESS_ALLOW_EDIT = 1000223;
	public static final int PROCESS_APPROVE = 1000263;

	private static final CLogger log = CLogger.getCLogger(ActivationActions.class);

	private ActivationActions() {
	}

	/** 1000220 Reject (was doIt branch + pbl_bln_rejectActFromConnActivation) */
	public static String reject(ProcessInfo pi, int newActivationId, int userId) {
		return statusAction(pi, newActivationId, false);
	}

	/** 1000223 Allow Edit (was doIt branch + pbl_bln_AllowEditActFromConnActivation) */
	public static String allowEdit(ProcessInfo pi, int newActivationId, int userId) {
		return statusAction(pi, newActivationId, true);
	}

	/** 1000263 Approve (was doIt branch + pbl_bln_ApproveActFromConnActivation) */
	public static String approve(ProcessInfo pi, int newActivationId, int userId) {
		ErrorDescription.pbl_bln_PrepareErrors();
		try {
			pbl_cls_ConnectionActivationDocument d = pbl_cls_ConnectionActivationDocument.pbl_stc_prepareDoc(new String[] { "act_connectioninfo" },
					newActivationId, userId);
			int docId = actDocId(d, newActivationId);
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
			int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
			int docs = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
			int ouId = pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF");
			Map<String, Object> ent = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_Entities where doce_doc_id_ref=" + docId);
			int bId = pbl_cls_DBChecks.getInt(ent, "DOCE_B_ID_REF");
			int cNo = pbl_cls_DBChecks.getInt(ent, "DOCE_CONSUMERNO");

			// cls_ReferenceNumber.pbl_int_IsReferenceNoActiveInMasterData
			int r = CuChecks.refNoActiveInMasterData(bId, ouId, cNo);
			if (0 != r)
				throw new AdempiereException(ErrorDescription.pbl_stc_getCompleteErrorDesc(r));
			if (docs != submitted)
				throw new AdempiereException("(Approve) Action is Allowed only for Submitted Connection Activation");

			boolean ok = d.pbl_bln_StartTransaction();
			if (ok)
				ok = d.pbl_bln_ApproveActivation(docId);
			if (ok)
				ok = d.pbl_bln_CommitTransaction();
			if (!ok) {
				d.pbl_bln_RollbackTransaction();
				String err = "Could not be Approved";
				if (d.AproveError != null && !d.AproveError.isEmpty())
					err += "\n" + d.AproveError;
				throw new AdempiereException(err);
			}
			String msg = "Approved successfully.";
			BillInstalmentWindow.closeAfterSubmit(pi, msg);
			return msg;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** Reject / Allow Edit: same code in Compiere except status, action, remarks and messages */
	private static String statusAction(ProcessInfo pi, int newActivationId, boolean allowEdit) {
		try {
			// Compiere: two-argument prepareDoc (user 0; the history user is the document's DOC_USR_ID_REF)
			pbl_cls_ConnectionActivationDocument d = pbl_cls_ConnectionActivationDocument.pbl_stc_prepareDoc(new String[] { "act_connectioninfo" },
					newActivationId);
			int docId = actDocId(d, newActivationId);
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
			int newStatus = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name",
					allowEdit ? "Editing Allowed" : "Rejected");
			int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
			int action = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name",
					allowEdit ? "Allow Edit" : "Reject");
			if (pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF") != submitted)
				throw new AdempiereException(allowEdit ? "(Allow Edit) Action is Allowed only for Submitted Activation"
						: "Reject Action is Allowed only for Submitted Activation");

			String str_UpdateDoc_Query = "update tbl_doc_index set doc_docs_id_ref=" + newStatus + ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id="
					+ docId;
			String str_History_Query = "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
					+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + docId + "," + "sysdate,"
					+ pbl_cls_DBChecks.getInt(idx, "DOC_USR_ID_REF") + "," + pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF") + ","
					+ pbl_cls_DBChecks.getInt(idx, "DOC_CURRENTVERSION") + ","
					+ (allowEdit ? "'Editing Allowed (From New Activation)'," : "'Rejected (From New Activation)',") + newStatus + "," + action + ")";

			boolean ok = d.pbl_bln_StartTransaction();
			if (ok)
				ok = d.pbl_bln_AddToTransaction(str_UpdateDoc_Query);
			if (ok)
				ok = d.pbl_bln_AddToTransaction(str_History_Query);
			if (!ok)
				log.warning("Status update / history of document " + docId + " failed (kept as in Compiere: only the delete result counts)");
			// Deleting From Compiere (Activation); kept as in Compiere: this result replaces the one above
			ok = d.pbl_bln_DeleteFromActWindow(newActivationId);
			if (!ok) {
				d.pbl_bln_RollbackTransaction();
				throw new AdempiereException("Deleting New Connection Activation Could not be Completed");
			}
			if (!d.pbl_bln_CommitTransaction())
				throw new AdempiereException((allowEdit ? "Allow Edit" : "Reject") + " could not be committed. Nothing was changed.");
			String msg = allowEdit ? "Editing Allowed successfully." : "Rejected successfully.";
			BillInstalmentWindow.closeAfterSubmit(pi, msg);
			return msg;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** DOC_ID of the newactivation row; Compiere's messages when there is no row / no doc id */
	private static int actDocId(pbl_cls_ConnectionActivationDocument d, int newActivationId) {
		d.pbl_bln_addNewTable("newactivation", "SELECT * FROM newactivation WHERE newactivation_id=" + newActivationId);
		if (!d.pbl_bln_isNextRowAvailable("newactivation"))
			throw new AdempiereException("Application Information Record Not Found !");
		int docId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("newactivation", "DOC_ID"));
		} catch (Exception ex) {
			log.log(Level.FINE, "DOC_ID", ex);
		}
		if (0 == docId)
			throw new AdempiereException("Document ID Not Found !");
		return docId;
	}
}
