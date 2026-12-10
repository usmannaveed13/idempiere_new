package com.lesco.process.util.cu.nca;

import java.util.Map;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of the Connection Activation branch (document type 3) of Compiere <code>org.compiere.lesco.CUQueueStateManager</code>
 * .pvt_bln_ApproveCUDocument (E:\lesco, lines 372-391), window 1000304 "Customer Updates Queue", button Approve 1000264:
 * <ol>
 * <li>{@link #queueChecks(int)}: cls_ReferenceNumber.pbl_int_IsReferenceNoActiveInMasterData with batch / consumer no of TBL_DOC_ENTITIES
 * and the OU of TBL_DOC_INDEX; an error ends the whole Approve (Compiere: return false), documents approved before stay approved</li>
 * <li>{@link #approve(int, int)}: the document is approved in its own transaction with pbl_cls_ConnectionActivationDocument
 * .pbl_bln_ApproveActivation; the caller adds the queue row delete and commits / rolls back (as for the other types)</li>
 * </ol>
 * Compiere has no other type-3 specific code in the queue (Reject / Allow Edit are generic).
 */
public final class ActApproveQueue {

	/** TBL_DOC_TYPES "Connection Activation" */
	public static final int DOCT_CONNECTION_ACTIVATION = 3;

	private ActApproveQueue() {
	}

	/** result of {@link #approve(int, int)} */
	public static final class Result {
		/** the document with its open transaction (never null) */
		public final pbl_cls_ConnectionActivationDocument doc;
		/** Compiere bln_IsExecuted */
		public final boolean executed;
		/** Compiere obj_ActDoc.AproveError (added to the messages when not executed) */
		public final String approveError;

		Result(pbl_cls_ConnectionActivationDocument doc, boolean executed, String approveError) {
			this.doc = doc;
			this.executed = executed;
			this.approveError = approveError;
		}
	}

	/**
	 * Reference no check before the approve. null = ok; else "\n" + error text of the code, which Compiere added to the messages before
	 * ending the Approve.
	 */
	public static String queueChecks(int docId) {
		ErrorDescription.pbl_bln_PrepareErrors();
		Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
		Map<String, Object> ent = pbl_cls_DBChecks.pbl_stc_map_firstRow("select  * from TBL_DOC_Entities where doce_doc_id_ref=" + docId);
		int r = CuChecks.refNoActiveInMasterData(pbl_cls_DBChecks.getInt(ent, "DOCE_B_ID_REF"), pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF"),
				pbl_cls_DBChecks.getInt(ent, "DOCE_CONSUMERNO"));
		if (0 != r)
			return "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(r);
		return null;
	}

	/** was the branch int_doct_id == int_Act_DocT_ID after the check: start the transaction and approve */
	public static Result approve(int docId, int userId) {
		pbl_cls_ConnectionActivationDocument d = new pbl_cls_ConnectionActivationDocument(userId);
		boolean executed = d.pbl_bln_StartTransaction();
		if (executed)
			executed = d.pbl_bln_ApproveActivation(docId);
		return new Result(d, executed, d.AproveError);
	}
}
