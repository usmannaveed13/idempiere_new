package com.lesco.process.util.cu.tariff;

import com.lesco.process.util.cu.pbl_cls_TariffLoadDocument;

/**
 * Port of the Change of Tariff/Load branch (document type 12) of Compiere <code>org.compiere.lesco.CUQueueStateManager</code>
 * .pvt_bln_ApproveCUDocument (E:\lesco, line 539): the document is approved in its own transaction with
 * pbl_cls_TariffLoadDocument.pbl_bln_ApproveTariffLoad; the caller adds the queue row delete and commits / rolls back (as for the other
 * types). Compiere has no type-12 specific check in the queue (the reference no checks belong to type 10 only); Reject and Allow Edit
 * of the queue are generic (no type-12 code).
 */
public final class TariffLoadQueue {

	/** TBL_DOC_TYPES "Change of Tariff/Load" */
	public static final int DOCT_TARIFF_LOAD = 12;

	private TariffLoadQueue() {
	}

	/** result of {@link #approve(int, int)} */
	public static final class Result {
		/** the document with its open transaction (null never) */
		public final pbl_cls_TariffLoadDocument doc;
		/** Compiere bln_IsExecuted */
		public final boolean executed;
		/** Compiere obj_TLDoc.AproveError (added to the messages when not executed) */
		public final String approveError;

		Result(pbl_cls_TariffLoadDocument doc, boolean executed, String approveError) {
			this.doc = doc;
			this.executed = executed;
			this.approveError = approveError;
		}
	}

	/** was the branch int_doct_id == int_TL_DocT_ID: start the transaction and approve */
	public static Result approve(int docId, int userId) {
		pbl_cls_TariffLoadDocument d = new pbl_cls_TariffLoadDocument(userId);
		boolean executed = d.pbl_bln_StartTransaction();
		if (executed)
			executed = d.pbl_bln_ApproveTariffLoad(docId);
		return new Result(d, executed, d.AproveError);
	}
}
