package com.lesco.process.process.cm;

/**
 * Compiere <code>org.compiere.apps.cm.pbl_cls_ImportSoftCopy</code> read the readings from an MS Access (.mdb) file on the user's PC over the
 * JDBC-ODBC bridge: not possible in a web server on Java 17, not ported. CMStateManager refuses Import Softcopy (1000125) before any data is
 * changed; this stub only keeps the ported code unchanged.
 */
class pbl_cls_ImportSoftCopy {

	pbl_cls_ImportSoftCopy(int p_int_docID, int p_int_batch, int p_int_subdiv, String p_str_type) {
	}

	boolean pbl_bln_SaveData() {
		return false;
	}
}
