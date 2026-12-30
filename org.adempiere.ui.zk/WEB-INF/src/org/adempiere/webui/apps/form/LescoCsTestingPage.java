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

	@Override
	protected void define() {
		part("Part A: find the customer");
		window(1000376, "Customer Services Panel", "Start here", "Find Customer", "Customer Detail", "Meters", "Transactions");
		arrow("Each button fills its box below (2 to 9) and scrolls to it. Print Bill opens the bill in a new browser tab");
		part("Part B: transactions (one box per button of box 1)");
		filledWindow(1000127, "Due Date Extension", "Filled by Due Date Extension", "Customer Detail", "Meter Detail",
				"Due Date Extension History", "Due Date Extension", "User", "Actions");
		filledWindow(1000409, "Bill Installment", "Filled by Bill Installments", "Customer Detail", "Meter Detail", "Heading",
				"Instalment History", "Bill Instalment", "User", "Actions");
		filledWindow(1000414, "Withdraw Installment", "Filled by Withdraw Installments", "Customer Detail", "Meter Detail", "Heading",
				"Instalment History", "Withdraw Instalment", "Actions");
		filledWindow(1000385, "Adjust PTV Fee", "Filled by Adjust PTV Fee", "Customer Detail", "Meter Detail", "Heading",
				"PTV Fee Adjustment History", "PTV Fee Adjustment", "User", "Actions");
		filledWindow(1000422, "WE Free Supply", "Filled by WE Free Supply", "Customer Detail", "Meter Detail", "WAPDA Employee Detail",
				"WE Free Supply", "Actions");
		filledWindow(1000403, "Withdraw LPS", "Filled by Withdraw LPS", "Customer Detail", "Meter Detail", "Heading", "Withdraw LPS History",
				"Withdraw LPS", "Actions");
		filledWindow(1000731, "CP-52", "Filled by CP-52", "Customer Details", "Meters Information", "Consumption History", "Adjustment Category",
				"For WAPDA Employee", "Current Meter Info", "Total Units", "Subsidies Adjustments", "Pre-approval", "Actions");
		filledWindow(1001173, "Change MDI History", "Filled by Change MDI History", "Customer Detail", "Meter Detail", "MDI Detail", "Actions");
		// read only windows: no box of their own, they open in the viewer box under the queue / finalized box (not loaded at the start)
		titles(1001175, "Change MDI History (view)", "Customer Detail", "Meter Detail", "MDI Detail", "Actions");
		titles(1000743, "CP-52 (view)", "Customer Details", "Meters Information", "Consumption History", "Adjustment Category",
				"For WAPDA Employee", "Current Meter Info", "Total Units", "Subsidies Adjustments", "Pre-approval", "Actions");
		arrow("Submit sends the transaction to the queue: box 10 (click Filter there)");

		part("Part C: approval (boxes 10 to 13)");
		window(1000393, "Customer Services Queue", "Submitted transactions. View Detail and Edit Transaction open it in box 11 below",
				"Filter", "Transactions", "Actions");
		viewer("Opened from the queue", "Empty. Tick one row in box 10 and click View Detail or Edit Transaction: the transaction opens here.");
		arrow("Approve or Reject moves the transaction to box 12 (Allow Edit lets Edit Transaction change it first)");
		window(1000420, "Finalized Customer Service Transactions", "Approved and rejected. View Details opens it in box 13 below, read only",
				"Filter", "Finalized Transactions", "Actions");
		viewer("Opened from the finalized list", "Empty. Tick one row in box 12 and click View Details: the transaction opens here, read only.");

		part("Part D: other");
		window(1000885, "Domestic Relief Control Panel", "Fields only: no documents of this type exist (same as Compiere)", "Filter",
				"Documents", "Actions");
		end("End of page. 12 windows and 2 viewer boxes.");
	}
}
