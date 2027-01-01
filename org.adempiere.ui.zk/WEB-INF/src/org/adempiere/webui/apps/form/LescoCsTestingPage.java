package org.adempiere.webui.apps.form;

import org.adempiere.webui.adwindow.LescoTestingPage;

/**
 * CS Testing Window: all windows of Customer Services on one page, see {@link LescoTestingPage}. The panel buttons fill the transaction
 * boxes of Part B; the queue / finalized buttons open the transaction in the viewer box right below them (no jump up). Both work because
 * their processes pass the ProcessInfo to BillInstalmentWindow.open / Cp52Window.open.
 * Tab titles are given for EVERY active tab in tab order (also the tabs without fields: "User", subsidies, pre-approval).
 */
@org.idempiere.ui.zk.annotation.Form
public class LescoCsTestingPage extends LescoTestingPage {

	private static final long serialVersionUID = -3927416624418813452L;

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

	// ===== UI plan, approved by Sir 1 Jan 2027 (new_ui\cs_panel_layout\IDEA_C_REVISED.html): new box layout, labels exactly as in the AD =====
	// Box 1 tested OK by the user 1 Jan; then (user) the same for all boxes of this page. A tab the layout does not name gets one open box
	// with its tab title; a tab without a field to show (e.g. "User") gets no box; a table without a name gets an open box.

	/** customer detail in 3 boxes (same columns in every CS window; CP-52 uses other names for 4 of them, a missing column is skipped) */
	private static final String[] CUSTOMER = { "CUSTOMER_NO", "CUSTOMERID", "REF_NO", "ReferenceNo", "Name", "PRESENT_OCCUPANT",
			"PRESENTOCCUPANT", "OLD_REF_NO", "ADDRESS", "NIC", "OCCUPANT_CNIC", "NTN", "GST", "GOVT_DEPARTMENT" };
	private static final String[] CONNECTION = { "CONNECTION_DATE", "CONNECTIONDATE", "TARIFF", "LOAD", "Classification", "RURAL_URBAN",
			"SEASON_STATUS", "NO_OF_MTR_SET", "NO_OF_ACS", "NO_OF_TVS", "SECURITY_AMOUNT", "BANK_GURANTEE", "ELECTRICITY_DUTY", "IT_EXEMPTION" };
	private static final String[] BILLING = { "BILLING_MONTH", "READING_DATE", "UNIT_BILLED", "BILL_AMOUNT", "DUE_DATE", "LAST_BILL_PAID",
			"AREAS_AGE", "UNPAID_DEBT", "DISPUTED_AMNT", "DETECTION_BILL", "INSTALMENT" };

	/** the 3 customer boxes of tab tabNo: Customer always open, Connection and Tariff / Billing closed with their key values in the title */
	private NewLayout customer(int windowId, int tabNo) {
		return newLayout(windowId).columns(6)
				.group(tabNo, "Customer", false, null, CUSTOMER)
				.group(tabNo, "Connection and Tariff", true, new String[] { "Tariff", "TARIFF", "Load", "LOAD", "", "Classification" }, CONNECTION)
				.group(tabNo, "Billing", true, new String[] { "Bill", "BILL_AMOUNT", "Due", "DUE_DATE", "Unpaid", "UNPAID_DEBT" }, BILLING)
				.wide("Name", "ADDRESS")
				.hide("CS_PANELFILTER_ID", "HEADINGFIELD"); // record ID; the heading line over a history (the history box has that title)
	}

	/**
	 * a transaction window of Part B (Due Date Extension, Bill Installment, ...): customer boxes (tab 0), meter detail closed (tab 1), the
	 * history closed (its date in the title), the transaction itself open (not named = one open box), Submit at the bottom of the screen
	 */
	private void transaction(int windowId, int historyTab, String historyTitle, String[] historyPeek, int buttonTab) {
		NewLayout l = customer(windowId, 0).group(1, "Meter Detail", true, new String[] { "Meter", "METERNUMBER", "", "METER_STATUS" });
		if (historyTab >= 0)
			l.group(historyTab, historyTitle, true, historyPeek);
		l.bar(buttonTab).line(buttonTab);
	}

	/** a queue window (Part C / D): filter in one line, the list in an open box, the buttons at the bottom of the screen */
	private void queue(int windowId, String listTitle) {
		newLayout(windowId).line(0).openTable(1, listTitle).bar(2);
	}

	/** CP-52 and CP-52 (view): same 10 tabs */
	private void cp52(int windowId) {
		customer(windowId, 0).group(1, "Meters Information", true, new String[] { "Meter", "METERNUMBER", "", "MeterStatus" })
				.group(2, "Consumption History", true, new String[] { "Month", "MONTH", "Units", "UNITS" })
				.group(4, "For WAPDA Employee", true, new String[] { "Total Amount", "TOTAL_AMOUNT" })
				.bar(9);
	}

	@Override
	protected void define() {
		part("Part A: find the customer");
		window(1000376, "Customer Services Panel", "Start here", "Find Customer", "Customer Detail", "Meters", "Transactions");
		// Tabs: 0 Find Customer (one line), 1 Customer Detail (3 named boxes), 2 Meters (table, closed), 3 Transactions (buttons at the bottom)
		customer(1000376, 1)
				.line(0) // Find Customer: Customer ID, Reference No, Details, Reset in one line (as in the design)
				.table(2, "Meters", "meter", "meters")
				.bar(3);
		arrow("Each button fills its box below (2 to 9) and scrolls to it. Print Bill opens the bill in a new browser tab");
		part("Part B: transactions (one box per button of box 1)");
		filledWindow(1000127, "Due Date Extension", "Filled by Due Date Extension", "Customer Detail", "Meter Detail",
				"Due Date Extension History", "Due Date Extension", "User", "Actions");
		transaction(1000127, 2, "Due Date Extension History", new String[] { "Date", "TRANSACTION_DATE", "Month", "BILL_MONTH" }, 5);
		filledWindow(1000409, "Bill Installment", "Filled by Bill Installments", "Customer Detail", "Meter Detail", "Heading",
				"Instalment History", "Bill Instalment", "User", "Actions");
		transaction(1000409, 3, "Instalment History", new String[] { "Date", "TRANSACTION_DATE", "Balance", "BALANCE_AMOUNT" }, 6);
		filledWindow(1000414, "Withdraw Installment", "Filled by Withdraw Installments", "Customer Detail", "Meter Detail", "Heading",
				"Instalment History", "Withdraw Instalment", "Actions");
		transaction(1000414, 3, "Instalment History", new String[] { "Date", "TRANSACTION_DATE", "Balance", "BALANCE_AMOUNT" }, 5);
		filledWindow(1000385, "Adjust PTV Fee", "Filled by Adjust PTV Fee", "Customer Detail", "Meter Detail", "Heading",
				"PTV Fee Adjustment History", "PTV Fee Adjustment", "User", "Actions");
		transaction(1000385, 3, "PTV Fee Adjustment History", new String[] { "Date", "TRANSACTION_DATE", "Amount", "Amount" }, 6);
		filledWindow(1000422, "WE Free Supply", "Filled by WE Free Supply", "Customer Detail", "Meter Detail", "WAPDA Employee Detail",
				"WE Free Supply", "Actions");
		transaction(1000422, 2, "WAPDA Employee Detail", new String[] { "EPF No.", "EPF_NO", "", "Name" }, 4);
		filledWindow(1000403, "Withdraw LPS", "Filled by Withdraw LPS", "Customer Detail", "Meter Detail", "Heading", "Withdraw LPS History",
				"Withdraw LPS", "Actions");
		transaction(1000403, 3, "Withdraw LPS History", new String[] { "Date", "TRANSACTION_DATE", "LPS", "LPS" }, 5);
		filledWindow(1000731, "CP-52", "Filled by CP-52", "Customer Details", "Meters Information", "Consumption History", "Adjustment Category",
				"For WAPDA Employee", "Current Meter Info", "Total Units", "Subsidies Adjustments", "Pre-approval", "Actions");
		cp52(1000731);
		filledWindow(1001173, "Change MDI History", "Filled by Change MDI History", "Customer Detail", "Meter Detail", "MDI Detail", "Actions");
		transaction(1001173, -1, null, null, 3);
		// read only windows: no box of their own, they open in the viewer box under the queue / finalized box (not loaded at the start)
		titles(1001175, "Change MDI History (view)", "Customer Detail", "Meter Detail", "MDI Detail", "Actions");
		transaction(1001175, -1, null, null, 3);
		titles(1000743, "CP-52 (view)", "Customer Details", "Meters Information", "Consumption History", "Adjustment Category",
				"For WAPDA Employee", "Current Meter Info", "Total Units", "Subsidies Adjustments", "Pre-approval", "Actions");
		cp52(1000743);
		arrow("Submit sends the transaction to the queue: box 10 (click Filter there)");

		part("Part C: approval (boxes 10 to 13)");
		window(1000393, "Customer Services Queue", "Submitted transactions. View Detail and Edit Transaction open it in box 11 below",
				"Filter", "Transactions", "Actions");
		queue(1000393, "Transactions");
		viewer("Opened from the queue", "Empty. Tick one row in box 10 and click View Detail or Edit Transaction: the transaction opens here.");
		arrow("Approve or Reject moves the transaction to box 12 (Allow Edit lets Edit Transaction change it first)");
		window(1000420, "Finalized Customer Service Transactions", "Approved and rejected. View Details opens it in box 13 below, read only",
				"Filter", "Finalized Transactions", "Actions");
		queue(1000420, "Finalized Transactions");
		viewer("Opened from the finalized list", "Empty. Tick one row in box 12 and click View Details: the transaction opens here, read only.");

		part("Part D: other");
		window(1000885, "Domestic Relief Control Panel", "Fields only: no documents of this type exist (same as Compiere)", "Filter",
				"Documents", "Actions");
		queue(1000885, "Documents");
		end("End of page. 12 windows and 2 viewer boxes.");
	}
}
