package com.lesco.process.process.cm;

/**
 * Compiere <code>org.compiere.apps.cm.pbl_cls_GenerateSoftCopy</code> wrote the MR pre-enter into an MS Access (.mdb) file chosen with a Swing
 * file chooser on the user's PC, over the JDBC-ODBC bridge. None of that exists in a web server on Java 17, so the class is not ported:
 * CMStateManager refuses "Generate Soft Copy" before any data is changed; this stub only keeps the ported code unchanged.
 */
class pbl_cls_GenerateSoftCopy {

	String str_filePath = "";

	pbl_cls_GenerateSoftCopy(int p_int_docID) {
	}

	boolean pbl_bln_SaveData() {
		return false;
	}

	boolean pbl_bln_Commit() {
		return false;
	}
}
