package com.lesco.process.process.cm;

/**
 * Port of Compiere <code>org.compiere.apps.cm.pbl_cls_CMDocument</code> (not in E:\cm; taken from the decompiled Compiere.jar):
 * a plain {@link pbl_cls_Document} for the Customer Metering classes.
 */
public class pbl_cls_CMDocument extends pbl_cls_Document {

	public pbl_cls_CMDocument() {
	}

	public pbl_cls_CMDocument(String[] names) {
		super(names);
	}

	public static pbl_cls_CMDocument pbl_stc_cmdoc_prepare(String[] names) {
		return new pbl_cls_CMDocument(names);
	}
}
