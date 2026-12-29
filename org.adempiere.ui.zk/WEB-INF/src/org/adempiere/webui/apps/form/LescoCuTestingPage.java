package org.adempiere.webui.apps.form;

import org.adempiere.webui.adwindow.LescoTestingPage;

/**
 * CU Testing Window: all windows of Customer Updates on one page, see {@link LescoTestingPage}; layout = the approved sketch
 * D:\lesco_fixes\new_test_windows\CU_TESTING_WINDOW_SKETCH.html. The panel buttons fill the update boxes of Part B; the queue / finalized buttons
 * open the document in the viewer box right below them. The Customer Updates code opens its windows without the ProcessInfo: the page then
 * uses the box clicked last (only when this page is the tab on screen).
 * Tab titles are given for EVERY active tab in tab order (the AD tab names, as in the sketch).
 */
@org.idempiere.ui.zk.annotation.Form
public class LescoCuTestingPage extends LescoTestingPage {

	private static final long serialVersionUID = 5147302285961734021L;

	private static final String[] CORRECTION_TABS = { "Customer Details", "Meters Information", "History", "Correction", "Approval Information",
			"Buttons" };
	private static final String[] MISC_TABS = { "Customer Details", "Meters Information", "History", "Execution Date", "Customer Attributes",
			"Misc Correction", "Other Charges", "Other Charges Detail", "Capital Cost", "Bank Guarantee", "Pre-Approvalinfo",
			"CABLE_OPERATOR_HEADER_MISC", "CABLE_OPERATOR_DETAIL_MISC", "Buttons" };
	private static final String[] MF_TABS = { "Customer Details", "Meters Information", "HeadingTab", "History", "HeadingTab", "Removed General",
			"HeadingTab", "Removed Industrial", "Pre-Approval Info", "Buttons" };
	private static final String[] NCA_TABS = { "Customer Information", "Customer Attributes", "Personal Information", "Buttons" };

	/** 22 windows of about 3 s each: a box loads its window when it comes near the screen or a button fills it */
	@Override
	protected boolean loadWhenShown() {
		return true;
	}

	/**
	 * The queue's "Connection Activation" (and Edit of a submitted activation) opens window 1000287: it goes to its own box 14, not to the
	 * viewer box 18. Box 13's own "Connection Activation" button never works (as in Compiere: table NEWACTIVATION_BUTTONS is not on LESCO).
	 */
	@Override
	protected boolean ownBoxFirst(int windowId) {
		return windowId == 1000287;
	}

	/** the CU code opens windows without the ProcessInfo: a button click always tells the server its box (View Details in box 17 -> box 18) */
	@Override
	protected boolean syncActiveOnButton() {
		return true;
	}

	/** the user asked (28 Dec): no "Data requeried" popup on this page (errors and other messages still pop up) */
	@Override
	protected boolean noRefreshPopup() {
		return true;
	}

	/** 29 Dec: box 1 froze after panel buttons (ZK re-measured every closed dropdown after each server response, ~6 s); see the base class */
	@Override
	protected boolean fastCombos() {
		return true;
	}

	/**
	 * Reference No (3 parts, com.lesco.webui WReferenceTypeEditor) has a fixed width; in the third column of a box it stuck out of the box
	 * border. On this page the parts may get narrower so the field stays inside its column (only when there is not enough room).
	 */
	private static final String CSS = ".lesco-tp-section .lesco-reftype{min-width:0 !important;max-width:100%;overflow:hidden;}"
			+ ".lesco-tp-section .lesco-reftype .z-hlayout{width:100% !important;max-width:100%;}"
			+ ".lesco-tp-section .lesco-reftype .z-hlayout-inner{flex:0 1 auto !important;min-width:0 !important;}"
			+ ".lesco-tp-section .lesco-reftype .z-hlayout-inner > *,.lesco-tp-section .lesco-reftype .z-combobox,"
			+ ".lesco-tp-section .lesco-reftype input{min-width:0 !important;max-width:100% !important;flex-shrink:1 !important;box-sizing:border-box;}";

	@Override
	protected void define() {
		org.zkoss.zul.Style style = new org.zkoss.zul.Style();
		style.setContent(CSS);
		appendChild(style);

		part("Part A: find the customer");
		window(1000340, "Customer Updates Panel", "Start here", "Filter", "Customer Details", "Meter Details", "Buttons");
		arrow("Each button fills its box below (2 to 12) and scrolls to it");

		part("Part B: customer updates (one box per button of box 1, same order as the buttons)");
		filledWindow(1000349, "Correction of Reference Number", "Filled by \"Correction of Reference No.\" in box 1", CORRECTION_TABS);
		filledWindow(1000341, "Correction of Name/Contacts", "Filled by \"Correction of Name/Contacts\" in box 1", CORRECTION_TABS);
		filledWindow(1000355, "Change of Name (Ownership)", "Filled by \"Change of Name (Ownership)\" in box 1", "Customer Details",
				"Meters Information", "History", "Correction", "Capital Cost and Security", "Bank Guarentee", "Preapproval Info", "Buttons");
		filledWindow(1000383, "Change of Tariff/Load", "Filled by \"Change of Tariff/Load\" in box 1", "Customer Details", "Meters Information",
				"History", "Tariff Correction", "Other Charges", "Other Charges Detail", "Capital Cost", "Bank Guarantee", "Meter Changed",
				"Removed General", "Removed Industrial", "No of Meters", "Installed General", "Installed Industrial", "Street Light Category",
				"Street Light Fixtures", "Pre-Approval Info", "Buttons");
		filledWindow(1000372, "Miscellaneous Updates", "Filled by \"Miscellaneous Updates\" in box 1", MISC_TABS);
		filledWindow(1000722, "Change of Multiplying Factor", "Filled by \"Change of Meter Information\" in box 1", MF_TABS);
		filledWindow(1000825, "Change of ED & Govt. Dept", "Filled by \"Change of ED&Govt. Dept\" in box 1", "ED_NameContacts_Detail",
				"ED_Changed_Correction", "ED_Changed_Buttons");
		filledWindow(1000833, "Change of Feeder and Transformer", "Filled by \"Change of Feeder Transformer\" in box 1", CORRECTION_TABS);
		filledWindow(1000838, "Corporate Updation", "Filled by \"Change of Corporate Info\" in box 1", "Customer Details", "ADDITION");
		filledWindow(1000893, "Change of Meter Service Rent", "Filled by \"Change of Meter/Service Rent\" in box 1", "cu_panel_customerdetail",
				"cu_meter information", "meter service rent", "meter service rent button");
		filledWindow(1001087, "FBR Tax Exemption", "Filled by \"FBR Tax Exemption\" in box 1", "Customer Information", "FBR ITExempt OLD Iformation",
				"FBR_ADD_NEWTXT", "FBR_Funching", "Fbr Submit button");
		// read only (RO) windows: no box of their own, they open in the viewer box under the queue / finalized box (not loaded at the start)
		titles(1000736, "Correction of Reference Number (RO)", CORRECTION_TABS);
		titles(1000734, "Correction of Name/Contacts (RO)", CORRECTION_TABS);
		titles(1000738, "Change of Name (Ownership) (RO)", "Customer Details", "Meters Information", "History", "Correction",
				"Capital Cost and Security", "Preapproval Info", "Bank Guarentee", "Buttons");
		titles(1000740, "Miscellaneous Updates (RO)", MISC_TABS);
		titles(1000724, "Change of Multiplying Factor (RO)", MF_TABS);
		titles(1000835, "Change of Feeder and Transformer (RO)", CORRECTION_TABS);
		titles(1000321, "New Connection Application (RO)", NCA_TABS);
		titles(1000309, "New Connection Activation (RO)", "Application Information", "Customer Attributes", "Personal Information",
				"Other Charges", "Other Charges Detail", "Capital Cost and Security", "Capital Cost and Security", "No of Meters / Sets",
				"General Meter(s) Information", "Industrial Meter(s) Information", "Street Light Category", "Street Light Fixtures",
				"cable_operator_header", "cable_operator_detail", "Buttons");
		arrow("Submit sends the update to the queue: box 17 (click Filter there)");

		part("Part C: new connection");
		window(1000110, "New Connection Application", "Own menu: type a new application here", NCA_TABS);
		filledWindow(1000287, "New Connection Activation", "Filled by \"Connection Activation\" in box 17 (queue)", "Application Information",
				"Customer Attributes", "Personal Information", "Other Charges", "Other Charges Detail", "Capital Cost and Security", "Bank Guarantee",
				"No of Meters / Sets", "General Meter(s) Information", "Industrial Meter(s) Information", "Street Light Category",
				"Street Light Fixtures", "cable_operator_header", "cable_operator_detail", "Pre-Approval Information", "Buttons");

		part("Part D: other entry forms (also go to the queue)");
		window(1001118, "Customer Occupant CNIC Entry Form", "Own menu: Customer ID -> Filter", "Filter Tab", "Customer Detail Informations",
				"occupantNIC");
		window(1000808, "Un Registered Consumers", "Own menu: type a new entry", "CU_CP136D");
		arrow("Submit of boxes 2 to 16 lists the document in the queue (box 17)");

		part("Part E: approval (boxes 17 to 20)");
		window(1000304, "Customer Updates Queue", "Submitted updates. View Details and Edit open it in box 18 below", "Filter", "Header", "Queue",
				"Buttons");
		viewer("Opened from the queue",
				"Empty. Tick one row in box 17 and click View Details or Edit: the document opens here (Connection Activation and Edit of an "
						+ "activation open in box 14).");
		arrow("Approve or Reject moves the document to box 19 (Allow Edit lets Edit change it first)");
		window(1000329, "Finalized Customer Updates", "Approved and rejected. View Details opens it in box 20 below, read only", "Filter",
				"Details", "Buttons");
		viewer("Opened from the finalized list", "Empty. Tick one row in box 19 and click View Details: the document opens here, read only.");

		part("Part F: security update (own panel and own queue)");
		window(1001149, "Customer Security Update Pannel", "Own menu: Customer ID -> Details -> Update Security", "Filter", "Customer Details",
				"Meter Details", "Buttons");
		filledWindow(1001151, "Security Update", "Filled by \"Update Security\" in box 21", "Customer Informations", "Security Update here");
		window(1001153, "Customer Security Update Queue", "Batch -> Filter, tick -> Approve / Reject", "Filter SUQ", "CSU_Queue", "SUQ_Buttons");

		part("Part G: import");
		window(1001215, "Self Purchase Meter Import.", "Own menu: Import CSV", "import");
		end("End of page. 22 windows and 2 viewer boxes. The 8 read-only (RO) copies have no box of their own: they open in box 18 or 20. "
				+ "Not on the page: ENC NEW CONNECTION STATUS IN CIBS (report, waits for the report files) and Change of AMI (window not on LESCO).");
	}
}
