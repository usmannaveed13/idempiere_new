package org.adempiere.webui.apps.form;

import org.adempiere.webui.adwindow.LescoTestingPage;

/** CM Testing Window: all windows of Customer Metering on one page, see {@link LescoTestingPage} */
@org.idempiere.ui.zk.annotation.Form
public class LescoCmTestingPage extends LescoTestingPage {

	private static final long serialVersionUID = 6110958377263920418L;

	/** 29 Dec (user): same dropdown speed fix as the CU page (FIX 12): closed dropdowns are not re-measured after every server response */
	@Override
	protected boolean fastCombos() {
		return true;
	}

	/** 29 Dec (user): like the CU page (FIX 8/9): no "Data requeried" / "Record saved" popup */
	@Override
	protected boolean noRefreshPopup() {
		return true;
	}

	@Override
	protected void define() {
		part("Part A: main work, from filter to finalize");
		window(1000208, "MR Control Panel", "Start here", "Filter", "MR Documents", "Actions");
		arrow("Keypunch MR fills box 2 and scrolls to it (a load factor document goes to box 3)");
		window(1000210, "MR Keypunch", "Filled by Keypunch MR", "Document", "Keypunch General", "Keypunch MDI", "Actions");
		arrow("Submit scrolls back to box 1 (click Filter there to see the new status)");
		window(1000882, "Load Factor Entry", "Filled by Keypunch MR or View Detail, load factor documents only", "Document",
				"Load Factor Customers", "Actions");
		arrow("View Detail in box 1 fills box 4 and scrolls to it");
		window(1000211, "MR View Details", "Filled by View Detail", "Document", "View Readings General", "View Readings MDI", "Actions");

		part("Part B: pre-enter");
		window(1000209, "MR Pre-Enter", "Fields only: no button opens it (Generate Pre-enter is hidden in Compiere too)", "Document", "Pre-Enter General", "Pre-Enter MDI", "Actions");
		halfWindow(1000829, "Generate Pre-enter Batch Wise", "New month: after box 8", "Generate");
		halfWindow(1000898, "MR Pre-enter Dat File", null, "Generate");

		part("Part C: provisional and audit");
		halfWindow(1000797, "Create Provisional MR", null, "Create");
		halfWindow(1001025, "MR Audit CSV File", "Process is switched off today", "Generate");
		halfWindow(1001027, "MR Audit File Import", null, "Import");
		end("End of page. 10 windows, 23 tabs.");
	}
}
