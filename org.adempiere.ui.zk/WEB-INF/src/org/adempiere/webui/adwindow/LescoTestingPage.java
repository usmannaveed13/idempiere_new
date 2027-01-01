package org.adempiere.webui.adwindow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.util.Callback;
import org.adempiere.webui.LayoutUtils;
import org.adempiere.webui.component.Tabpanel;
import org.adempiere.webui.component.ToolBarButton;
import org.adempiere.webui.desktop.IDesktop;
import org.adempiere.webui.panel.ADForm;
import org.adempiere.webui.panel.ITabOnCloseHandler;
import org.adempiere.webui.session.SessionManager;
import org.compiere.model.GridTab;
import org.compiere.model.MQuery;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;
import org.compiere.util.Util;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.HtmlBasedComponent;
import org.zkoss.zk.ui.IdSpace;
import org.zkoss.zk.ui.Page;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.Button;
import org.zkoss.zul.Div;
import org.zkoss.zul.Label;
import org.zkoss.zul.Style;
import org.zkoss.zul.Timer;
import org.zkoss.zul.Vlayout;

/**
 * LESCO testing window: ONE page with vertical scrolling that holds all windows of a module, in the order of the work. Every window stands in
 * its own box with a title, every tab of it in an inner box with a title (Consolidated View). The boxes hold the REAL windows (ADWindow, own
 * window number), so all fields, buttons, callouts and rules are the ones of the real window; nothing is copied.
 * <ul>
 * <li>A button that opens a window of this page fills its box and scrolls to it ({@link #openInPage}).</li>
 * <li>A button that closes its own window empties its box and goes back to the box it came from ({@link #closeSection}).</li>
 * <li>One toolbar at the top (Save, New, Refresh, Find): it works on the box the user clicked last.</li>
 * </ul>
 * A module page is a subclass that only lists its windows in {@link #define()}. Windows outside such a page are not affected.
 */
public abstract class LescoTestingPage extends ADForm {

	private static final long serialVersionUID = 3286754109325511873L;

	private static final CLogger log = CLogger.getCLogger(LescoTestingPage.class);

	/** event of the browser: the user clicked in a box */
	private static final String ON_LESCO_ACTIVE = "onLescoActiveSection";

	/** max height (px) of a table in the page, a longer table scrolls inside its box */
	private static final int TABLE_MAX_HEIGHT = 340;

	/** a first tab with more records starts with a new record instead of the find dialog */
	private static final int MAX_RECORDS_ON_OPEN = 100;

	/** boxes, titles, fields, tables and buttons look like D:\lesco_fixes\new_test_windows\CM_TESTING_WINDOW_SKETCH.html */
	private static final String CSS = ".lesco-tp-root{position:absolute;top:0;left:0;right:0;bottom:0;display:flex;flex-direction:column;background:#dfe5ec;}"
			+ ".lesco-tp-norths{height:0;overflow:hidden;flex:none;}"
			+ ".lesco-tp-scroll{flex:1 1 auto;min-height:0;overflow:auto;position:relative;}"
			+ ".lesco-tp-page{max-width:1280px;min-height:100%;margin:0 auto;background:#fff;padding:0 18px 30px;box-sizing:border-box;}"
			+ ".lesco-tp-bar{position:sticky;top:0;z-index:10;background:#fff;padding:10px 0;border-bottom:1px solid #b9c5d3;display:flex;gap:14px;align-items:center;flex-wrap:wrap;}"
			+ ".lesco-tp-bar .z-label{color:#56677a;font-size:13px;}.lesco-tp-bar .z-label.lesco-tp-name{font-size:15px;font-weight:700;color:#22303f;}"
			+ ".lesco-tp-bar .z-button{border:1px solid #c3cedb;border-radius:4px;padding:4px 10px;background:#f5f7fa;color:#22303f;font-size:13px;"
			+ "min-height:0;height:auto;line-height:1.3;}.lesco-tp-bar .z-button:hover{background:#e6ecf3;}"
			+ ".lesco-tp-part{margin:26px 0 8px;}.lesco-tp-part .z-label{font-size:15px;font-weight:600;color:#22303f;}"
			+ ".lesco-tp-arrow{text-align:center;padding:4px 0;}.lesco-tp-arrow .z-label{color:#1f3b5c;font-weight:600;font-size:13px;}"
			+ ".lesco-tp-end{margin-top:22px;border-top:1px solid #b9c5d3;padding-top:10px;}.lesco-tp-end .z-label{color:#44566a;font-size:13px;}"
			+ ".lesco-tp-row{display:grid;grid-template-columns:repeat(auto-fit,minmax(420px,1fr));gap:0 14px;align-items:start;}"
			+ ".lesco-tp-section{border:2px solid #2f5f98;border-radius:6px;margin:8px 0;padding:0 12px 12px;box-sizing:border-box;background:#fff;min-width:0;}"
			+ ".lesco-tp-head{margin:0 -12px 12px;padding:8px 12px;background:#2f5f98;border-radius:3px 3px 0 0;display:flex;gap:10px;align-items:center;flex-wrap:wrap;}"
			+ ".lesco-tp-head .z-label{color:#fff;font-size:15px;font-weight:600;}"
			+ ".lesco-tp-head .z-label.lesco-tp-no{background:#fff;color:#2f5f98;border-radius:3px;padding:0 8px;}"
			+ ".lesco-tp-head .z-label.lesco-tp-hint{margin-left:auto;font-size:12px;font-weight:400;}"
			// every container of a window gets the height of its content: ZK lets them fill the free height of their parent (flex),
			// and in a page that scrolls there is no free height, so they had the height 0 and all boxes lay over each other
			+ ".lesco-tp-cv{position:relative;min-height:40px;}"
			+ ".lesco-tp-cv .adwindow-layout:has(.lesco-cv-layout):not([style*='none']),"
			+ ".lesco-tp-cv .adwindow-layout :has(.lesco-cv-layout):not([style*='display:none']):not([style*='display: none'])"
			+ "{display:block !important;position:relative !important;flex:none !important;height:auto !important;min-height:0 !important;max-height:none !important;"
			+ "width:auto !important;margin:0 !important;padding:0 !important;overflow:visible !important;background:#fff !important;}"
			+ ".lesco-tp-cv .adwindow-layout:not(:has(.lesco-cv-layout)){visibility:hidden;}" // not the Tab View for a moment first
			+ ".lesco-tp-cv .lesco-cv-layout{height:auto !important;width:auto !important;overflow:visible !important;flex:none !important;"
			+ "margin:0 !important;border:none !important;}"
			+ ".lesco-tp-cv .lesco-cv-layout>.z-vlayout-inner>*{flex:0 0 100% !important;max-width:100% !important;}"
			+ ".lesco-tp-cv .lesco-cv-layout .adtab-form{height:auto !important;overflow:visible !important;background:#fff !important;}"
			// box of a tab, its title stands in the border
			+ ".lesco-tp-cv .consolidated-3col-grid,.lesco-tp-cv [data-lesco-title]{border:1px solid #9fb2c8 !important;border-radius:4px !important;"
			+ "margin:16px 0 4px !important;padding:14px 12px 10px !important;position:relative !important;width:100% !important;max-height:none !important;"
			+ "min-height:0 !important;overflow:visible !important;background:#fff !important;box-sizing:border-box !important;}"
			+ ".lesco-tp-cv .lesco-cv-section-title,.lesco-tp-cv [data-lesco-title]::before{position:absolute !important;top:-10px !important;left:10px;"
			+ "background:#fff !important;padding:0 6px !important;margin:0 !important;border:none !important;box-shadow:none !important;line-height:18px;z-index:1;}"
			+ ".lesco-tp-cv [data-lesco-title]::before{content:attr(data-lesco-title);}"
			+ ".lesco-tp-cv [data-lesco-title]::before,.lesco-tp-cv [data-lesco-title]::after{font-family:'Segoe UI',Arial,sans-serif;}"
			+ ".lesco-tp-cv .lesco-cv-section-title .z-label,.lesco-tp-cv [data-lesco-title]::before{font-weight:600 !important;color:#1f3b5c !important;"
			+ "font-size:12.5px !important;}"
			+ ".lesco-tp-cv [data-lesco-title]{display:flex;flex-direction:column;}.lesco-tp-cv [data-lesco-title]>*{margin:0 !important;}"
			+ ".lesco-tp-cv [data-lesco-note]::after{content:attr(data-lesco-note);order:-1;color:#56677a;font-size:12px;margin-bottom:8px;}"
			// fields: three in a row, label on the right side of its place, input over the rest; the buttons in one row below
			+ ".lesco-tp-cv .consolidated-3col-grid{grid-template-columns:repeat(3,minmax(0,1fr)) !important;gap:7px 20px !important;justify-content:stretch !important;}"
			+ ".lesco-tp-row .lesco-tp-cv .consolidated-3col-grid{grid-template-columns:repeat(2,minmax(0,1fr)) !important;}"
			+ ".lesco-tp-cv .lesco-cv-spacer,.lesco-tp-cv .lesco-cv-group-title{display:none !important;}"
			+ ".lesco-tp-cv .consolidated-field-wrap{grid-column:auto !important;margin:0 !important;padding:0 !important;gap:8px !important;min-height:24px;}"
			+ ".lesco-tp-cv .consolidated-field-wrap>:first-child:not(:only-child){flex:0 0 150px !important;max-width:150px !important;text-align:right !important;}"
			+ ".lesco-tp-row .lesco-tp-cv .consolidated-field-wrap>:first-child:not(:only-child){flex-basis:96px !important;max-width:96px !important;}"
			+ ".lesco-tp-cv .consolidated-field-wrap>:first-child .z-label{font-size:13px !important;color:#22303f;}"
			+ ".lesco-tp-cv .consolidated-field-wrap>:last-child:not(.z-checkbox):not(:first-child){flex:1 1 0 !important;width:auto !important;max-width:none !important;}"
			+ ".lesco-tp-cv .consolidated-field-wrap .number-box>.z-decimalbox{width:100% !important;}"
			+ ".lesco-tp-cv .consolidated-button-row{grid-column:1 / -1 !important;order:1;display:flex !important;flex-wrap:wrap;gap:8px !important;margin:3px 0 0 !important;}"
			+ ".lesco-tp-cv .consolidated-button-row .z-button{background:#0b78d0 !important;border:1px solid #0b78d0 !important;color:#fff !important;border-radius:4px !important;"
			+ "padding:4px 14px !important;font-weight:600 !important;font-size:12.5px !important;height:27px !important;line-height:17px !important;"
			+ "min-width:0 !important;width:auto !important;flex:0 0 auto !important;}"
			+ ".lesco-tp-cv .consolidated-button-row .z-button:hover{background:#0963ad !important;}"
			+ ".lesco-tp-cv .consolidated-button-row .z-button[disabled]{opacity:.55;}"
			// tables
			+ ".lesco-tp-cv .consolidated-custom-table{width:100% !important;border:none !important;}"
			+ ".lesco-tp-cv .consolidated-custom-table tr:first-child>td{border:1px solid #c3cedb !important;padding:4px 6px !important;}"
			+ ".lesco-tp-cv .consolidated-custom-table tr:first-child>td .z-label{font-size:11.5px;font-weight:600;color:#22303f;line-height:1.25;}"
			+ ".lesco-tp-cv .consolidated-custom-table tr:not(:first-child)>td .z-label{font-size:11.5px;}"
			// ===== new box layout (UI plan, Sir 1 Jan 2027), only in a box with the class lesco-nl (see newLayout) =====
			// icon "show / hide all boxes" in the title line of the box
			// (same icon as IDEA_C_REVISED.html: white arrows out = show all, arrows in = hide all; the arrows are an SVG picture)
			+ ".lesco-tp-head .z-button.lesco-nl-all{background-color:transparent !important;border:1px solid rgba(255,255,255,.6) !important;"
			+ "border-radius:6px !important;width:34px !important;height:26px !important;min-width:0 !important;min-height:0 !important;"
			+ "padding:0 !important;box-shadow:none !important;cursor:pointer;background-repeat:no-repeat !important;"
			+ "background-position:center !important;background-size:16px 16px !important;"
			+ "background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16' fill='none' stroke='white' "
			+ "stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M4 6l4-4 4 4M4 10l4 4 4-4'/%3E%3C/svg%3E\") !important;}"
			+ ".lesco-tp-head .z-button.lesco-nl-all.lesco-nl-all-open{"
			+ "background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16' fill='none' stroke='white' "
			+ "stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M4 2l4 4 4-4M4 14l4-4 4 4'/%3E%3C/svg%3E\") !important;}"
			+ ".lesco-tp-head .z-button.lesco-nl-all:hover{background-color:rgba(255,255,255,.15) !important;}"
			+ LescoTestingPage.NL_CSS
			+ "@media (max-width:800px){.lesco-tp-cv .consolidated-3col-grid{grid-template-columns:minmax(0,1fr) !important;}.lesco-tp-row{grid-template-columns:minmax(0,1fr);}}";

	/**
	 * CSS of the new box layout in a testing page (part of {@link #CSS}); {@link #REAL_CSS} is the same for a normal window (scope lesco-nlw
	 * instead of the testing page's classes)
	 */
	private static final String NL_CSS =
			// the tab box of a form with named boxes holds only these boxes (no frame, no title of its own)
			".lesco-tp-cv .consolidated-3col-grid.lesco-nl-host{display:flex !important;flex-direction:column !important;gap:10px !important;"
			+ "border:none !important;padding:0 !important;margin:12px 0 4px !important;background:transparent !important;}"
			+ ".lesco-tp-cv .lesco-nl-host>.lesco-cv-section-title{display:none !important;}"
			+ ".lesco-nl .lesco-tp-cv .consolidated-3col-grid.lesco-nl-empty{display:none !important;}" // a tab without a field to show
			// a named box: title line (click = open / close), body with the fields (label above the box) or the table
			+ ".lesco-tp-cv .lesco-nl-grp{border:1px solid #9fb2c8;border-radius:6px;overflow:hidden;background:#fff;box-sizing:border-box;}"
			+ ".lesco-tp-cv .lesco-cv-layout>.z-vlayout-inner>.lesco-nl-grp{margin:12px 0 4px;}"
			+ ".lesco-tp-cv .lesco-nl-ghead{background:#e4e9f0;padding:6px 12px;display:flex;align-items:center;gap:10px;}"
			+ ".lesco-tp-cv .lesco-nl-grp:not(.lesco-nl-closed)>.lesco-nl-ghead{border-bottom:1px solid #cfd5de;}"
			+ ".lesco-tp-cv .lesco-nl-ghead .z-label.lesco-nl-gtitle{font-weight:600;font-size:13px;color:#1f3b5c;}"
			+ ".lesco-tp-cv .lesco-nl-click{cursor:pointer;user-select:none;}.lesco-tp-cv .lesco-nl-click:hover{background:#d8e0ea;}"
			+ ".lesco-tp-cv .lesco-nl-click>.lesco-nl-gtitle::before{content:'\\25BE';display:inline-block;width:15px;}"
			+ ".lesco-tp-cv .lesco-nl-closed>.lesco-nl-click>.lesco-nl-gtitle::before{content:'\\25B8';}"
			+ ".lesco-tp-cv .lesco-nl-ghead .z-label.lesco-nl-peek{font-size:12.5px;color:#4f596a;}"
			+ ".lesco-tp-cv .lesco-nl-grp:not(.lesco-nl-closed) .lesco-nl-peek{display:none;}"
			+ ".lesco-tp-cv .lesco-nl-ghead .z-label.lesco-nl-hint{margin-left:auto;font-size:11.5px;color:#4f596a;}"
			+ ".lesco-tp-cv .lesco-nl-grp.lesco-nl-closed>.lesco-nl-gbody{display:none !important;}"
			+ ".lesco-tp-cv .lesco-nl-gbody{padding:10px 12px;box-sizing:border-box;}"
			// fields: label above the box; wide fields take two places
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap{margin:0 !important;padding:0 !important;gap:3px !important;min-width:0;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap.lesco-nl-wide{grid-column:span 2 !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap>:first-child:not(:only-child){flex:none !important;max-width:none !important;"
			+ "text-align:left !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap>:first-child .z-label{font-size:11.5px !important;font-weight:600;color:#3d4655 !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap>:last-child:not(:first-child){flex:none !important;width:100% !important;"
			+ "max-width:none !important;}"
			// the table in its box: no second frame
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody>.lesco-nl-tbl{border:none !important;margin:0 !important;padding:0 !important;width:100% !important;"
			+ "min-height:0 !important;}"
			// round corners of the field boxes of the box (inputs; a dropdown / date box keeps its button joined on the right)
			+ ".lesco-nl .lesco-tp-cv input.z-textbox,.lesco-nl .lesco-tp-cv textarea.z-textbox,.lesco-nl .lesco-tp-cv .z-decimalbox,"
			+ ".lesco-nl .lesco-tp-cv .z-intbox,.lesco-nl .lesco-tp-cv .z-longbox{border-radius:6px !important;}"
			+ ".lesco-nl .lesco-tp-cv .z-combobox-input,.lesco-nl .lesco-tp-cv .z-datebox-input{border-radius:6px 0 0 6px !important;}"
			+ ".lesco-nl .lesco-tp-cv .z-combobox-button,.lesco-nl .lesco-tp-cv .z-datebox-button{border-radius:0 6px 6px 0 !important;}"
			// colours of the field boxes as in IDEA_C_REVISED.html (user, 1 Jan 2027): a box to type in = white with a grey-blue
			// border; a read-only box = light grey #eaeaea with a lighter border and black text (not faded)
			+ ".lesco-nl .lesco-tp-cv .consolidated-field-wrap :is(input.z-textbox,textarea.z-textbox,input.z-decimalbox,input.z-intbox,"
			+ "input.z-longbox,input.z-numberbox,.z-combobox-input,.z-datebox-input,.z-combobox-button,.z-datebox-button)"
			+ "{border:1px solid #aab3c0 !important;background:#fff !important;color:#111 !important;font-size:12.5px !important;}"
			+ ".lesco-nl .lesco-tp-cv .consolidated-field-wrap :is(input,textarea):is([readonly],[disabled]),"
			+ ".lesco-nl .lesco-tp-cv .consolidated-field-wrap :is(.z-combobox-readonly,.z-combobox-disabled,.z-datebox-readonly,"
			+ ".z-datebox-disabled) :is(.z-combobox-input,.z-datebox-input,.z-combobox-button,.z-datebox-button)"
			+ "{border-color:#c3c9d2 !important;background:#eaeaea !important;color:#111 !important;-webkit-text-fill-color:#111;opacity:1 !important;}"
			+ ".lesco-nl .lesco-tp-cv .consolidated-field-wrap :is(.z-combobox-input,.z-datebox-input){border-right:none !important;}"
			// in the named boxes (Customer, Connection and Tariff, Billing) every field box is grey as in the design, also one that can
			// be typed in (look only: typing still works); Find Customer stays white
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-gbody .consolidated-field-wrap :is(input.z-textbox,textarea.z-textbox,input.z-decimalbox,"
			+ "input.z-intbox,input.z-longbox,input.z-numberbox,.z-combobox-input,.z-datebox-input,.z-combobox-button,.z-datebox-button)"
			+ "{border-color:#c3c9d2 !important;background:#eaeaea !important;color:#111 !important;-webkit-text-fill-color:#111;opacity:1 !important;}"
			// a tab in one line (Find Customer): fields and buttons side by side, as in the design
			+ ".lesco-nl .lesco-tp-cv .consolidated-3col-grid.lesco-nl-line{display:flex !important;flex-wrap:wrap !important;align-items:center !important;"
			+ "gap:10px 18px !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-line>.consolidated-field-wrap{flex:0 0 auto !important;width:auto !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-line>.consolidated-field-wrap>:first-child:not(:only-child){flex:0 0 auto !important;max-width:none !important;"
			+ "text-align:left !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-line>.consolidated-field-wrap>:last-child:not(:first-child){flex:0 0 auto !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-line>.consolidated-field-wrap input.z-textbox{width:150px !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-nl-line>.consolidated-button-row{order:0 !important;margin:0 !important;flex:0 0 auto !important;}"
			// the buttons tab stays at the bottom of the screen while the user scrolls through the box (sticky inside the window layout)
			+ ".lesco-nl .lesco-tp-cv .lesco-cv-layout>.z-vlayout-inner>*:has(.lesco-nl-bar),"
			+ ".lesco-nl .lesco-tp-cv .lesco-cv-layout>.z-vlayout-inner:not([style*='display: contents']):has(.lesco-nl-bar)"
			+ "{position:sticky !important;bottom:0 !important;z-index:6 !important;}"
			+ ".lesco-nl .lesco-tp-cv .lesco-cv-layout>.z-vlayout-inner>*:has(.lesco-nl-bar) *:has(.lesco-nl-bar){overflow:visible !important;}"
			+ ".lesco-nl .lesco-tp-cv .consolidated-3col-grid.lesco-nl-bar{background:#f3f5f8 !important;border-top:2px solid #1d5fa6 !important;"
			+ "box-shadow:0 -4px 10px rgba(20,30,50,.12);margin-bottom:0 !important;}"
			+ ".lesco-nl .lesco-tp-cv .consolidated-3col-grid.lesco-nl-bar>.lesco-cv-section-title{background:#f3f5f8 !important;}"
			+ "@media (max-width:900px){.lesco-nl .lesco-tp-cv .lesco-nl-gbody.lesco-nl-fields{grid-template-columns:repeat(3,minmax(0,1fr)) !important;}}";

	/** an SVG picture of the "show / hide all boxes" arrows in colour c (out = show all, in = hide all), for a CSS background-image */
	private static String arrows(String c, boolean in) {
		return "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16' fill='none' stroke='" + c + "' "
				+ "stroke-width='1.8' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='"
				+ (in ? "M4 2l4 4 4-4M4 14l4-4 4 4" : "M4 6l4-4 4 4M4 10l4 4 4-4") + "'/%3E%3C/svg%3E\")";
	}

	/**
	 * CSS of the new layout in a normal window (class lesco-nlw on the window, see realWindowStyle): the rules of the testing page for the
	 * boxes, then what differs in a normal window (12px side margins like its other sections, the icon in the toolbar)
	 */
	private static final String REAL_CSS = NL_CSS.replace(".lesco-nl .lesco-tp-cv", ".lesco-nlw").replace(".lesco-tp-cv", ".lesco-nlw")
			+ ".lesco-nlw .consolidated-3col-grid.lesco-nl-host{margin:6px 12px !important;box-shadow:none !important;}"
			+ ".lesco-nlw .lesco-cv-layout>.z-vlayout-inner>.lesco-nl-grp{margin:6px 12px !important;flex:1 1 calc(100% - 24px) !important;"
			+ "max-width:calc(100% - 24px) !important;}"
			+ ".lesco-nlw .consolidated-3col-grid.lesco-nl-bar{margin:6px 12px 0 !important;}"
			// toolbar icon "show / hide all boxes": same arrows as the design, dark on the light toolbar
			+ ".z-toolbarbutton.lesco-nlw-all{width:30px !important;min-width:30px;height:26px;background-repeat:no-repeat !important;"
			+ "background-position:center !important;background-size:16px 16px !important;background-image:" + arrows("%231f3b5c", false)
			+ " !important;}"
			+ ".z-toolbarbutton.lesco-nlw-all.lesco-nl-all-open{background-image:" + arrows("%231f3b5c", true) + " !important;}"
			+ LescoTestingPage.COMPACT_CSS;

	/**
	 * compact look approved by Sir 1 Jan 2027 (new_ui\cs_panel_layout\COMPACT_DEMO.html, changes 1-7; 8 "8 in a row" was off): only in a
	 * normal window whose layout says compact() (class lesco-nlw-compact next to lesco-nlw, see realWindowStyle)
	 */
	private static final String COMPACT_CSS =
			// 1 labels 10px, 1px above their field box
			".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .consolidated-field-wrap{gap:1px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .consolidated-field-wrap>:first-child .z-label{font-size:10px !important;line-height:1.2 !important;}"
			// 2 field boxes 24px high, values 12.5px (also Find Customer, its labels with the value size as in the demo)
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-field-wrap :is(input.z-textbox,input.z-decimalbox,input.z-intbox,input.z-longbox,"
			+ "input.z-numberbox,.z-combobox-input,.z-datebox-input){height:24px !important;min-height:0 !important;font-size:12.5px !important;"
			+ "padding-top:0 !important;padding-bottom:0 !important;line-height:22px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-field-wrap :is(.z-combobox-button,.z-datebox-button){height:24px !important;"
			+ "min-height:0 !important;line-height:22px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-field-wrap textarea.z-textbox{font-size:12.5px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-line .consolidated-field-wrap>:first-child .z-label{font-size:12.5px !important;}"
			// 3 less space between the fields
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody.lesco-nl-fields{gap:5px 10px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-3col-grid.lesco-nl-line{gap:6px 14px !important;}"
			// 4 less padding in the boxes, lower title line, less space between the boxes
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody{padding:6px 10px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-ghead{padding:4px 10px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-ghead .z-label.lesco-nl-gtitle{font-size:13px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-3col-grid.lesco-nl-host{gap:6px !important;margin:3px 12px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-cv-layout>.z-vlayout-inner>.lesco-nl-grp{margin:3px 12px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-3col-grid.lesco-nl-line{padding:7px 10px !important;margin-top:4px !important;"
			+ "margin-bottom:4px !important;}"
			// 5 no "click to open / close" text (the title shows it on mouse-over)
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-ghead .z-label.lesco-nl-hint{display:none !important;}"
			// 6 smaller buttons: Details, Reset and the buttons at the bottom
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-button-row .z-button{height:26px !important;min-height:0 !important;font-size:12.5px !important;"
			+ "padding:0 10px !important;line-height:24px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-button-row{gap:6px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .consolidated-3col-grid.lesco-nl-bar{padding:6px 10px !important;}"
			// 7 lower rows in the Meters table
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-tbl .consolidated-custom-table td{padding:3px 6px !important;}"
			// user 1 Jan (screenshot vs the demo), mismatch 1: the bottom line of Reference No boxes 1 and 2 (Batch, OU dropdowns) was cut.
			// The round border now sits on the outer dropdown frame (24px); the arrow keeps its look with a line on its left side.
			// The calculator of box 3 and the arrows stay as they are (user: "dropdown sign is fine ... only lower line is vanish")
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-line .lesco-reftype .z-combobox{display:inline-flex !important;align-items:stretch !important;"
			+ "border:1px solid #aab3c0 !important;border-radius:6px !important;background:#fff !important;overflow:hidden !important;"
			+ "height:24px !important;box-sizing:border-box !important;vertical-align:middle !important;}"
			// (the bottom line of boxes 1 and 2 was cut: the border now sits on the outer dropdown frame, nothing around it clips)
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-line .lesco-reftype :is(.editor-box,.z-hlayout,.z-hlayout-inner,.z-div){overflow:visible !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-line .lesco-reftype .z-combobox-input{border:none !important;border-radius:0 !important;"
			+ "height:22px !important;line-height:22px !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-line .lesco-reftype .z-combobox-button{border:none !important;"
			+ "border-left:1px solid #aab3c0 !important;border-radius:0 !important;height:22px !important;line-height:22px !important;}"
			// mismatch 2: Status (a read-only dropdown with a zoom label) looks like the other boxes: label not underlined (a click on it still
			// zooms), no dropdown shape in the named boxes (read only there): one grey round box over the full width
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .idempiere-zoomable-label{text-decoration:none !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .consolidated-field-wrap :is(.z-combobox-button,.z-datebox-button){display:none !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .consolidated-field-wrap :is(.z-combobox,.z-datebox){width:100% !important;display:flex !important;}"
			+ ".lesco-nlw.lesco-nlw-compact .lesco-nl-gbody .consolidated-field-wrap :is(.z-combobox-input,.z-datebox-input){width:100% !important;"
			+ "border-radius:6px !important;border:1px solid #c3c9d2 !important;background:#eaeaea !important;color:#111 !important;"
			+ "-webkit-text-fill-color:#111;opacity:1 !important;}";

	/** AD_SysConfig switch of the compact look of a normal window with compact(): N = the look before it (no row = Y) */
	private static final String COMPACT_SWITCH = "LESCO_UI_CS_PANEL_COMPACT";

	/** a div with its own ids: every window has a component with the id "breadCrumb" */
	private static class SpaceDiv extends Div implements IdSpace {
		private static final long serialVersionUID = 1L;
	}

	/** one box of the page */
	private static class Section {
		int index;
		int windowId;
		String title;
		String[] tabTitles;
		Div box;
		Div body;
		SpaceDiv north; // place of the (not shown) toolbar of the window
		EmbeddedWindow window;
		boolean opened; // tried once
		int openedBy = 0; // box to go back to
		int checks = 0; // > 0: the timer still has to finish the view
		boolean startEmpty; // filled by a button of another box: starts without a record (see filledWindow())
		int viewerOf = -1; // >= 0: viewer box, starts empty and shows any window a button of box viewerOf opens (see viewer())
		Label titleLabel;
		String emptyText;
		boolean wanted; // loadWhenShown(): the box came near the screen, its window may be loaded now
		long wantedAt; // order of the wish: the box asked for last (the one on the screen now) is loaded first
		Div head; // title line of the box
		final LayoutHost host = new LayoutHost(); // new layout: icon "show / hide all boxes" (title line) + the boxes of the window shown now
	}

	/** a real window in a box; it is registered in the desktop like every window */
	private static class EmbeddedWindow extends ADWindow {
		final LescoTestingPage page;
		final Section section;

		EmbeddedWindow(LescoTestingPage page, Section section, MQuery query) {
			super(Env.getCtx(), section.windowId, query);
			this.page = page;
			this.section = section;
		}
	}

	/** open testing pages (weak: a page that is gone is dropped by itself); used when a button does not say which box it was clicked in */
	private static final java.util.Set<LescoTestingPage> PAGES = java.util.Collections
			.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

	private final List<Section> sections = new ArrayList<>();
	/** box opened last by a button of another box, and when (see closeSection: a Submit that also opens the next box) */
	private Section lastOpened;
	private long lastOpenedAt;
	/** box title and tab titles of every window of the page (window() and titles()), used by the viewer boxes */
	private final Map<Integer, String[]> windowTitles = new HashMap<>();
	private Div norths; // the toolbars of the windows, without height: Consolidated View hides their buttons anyway
	private Div scroll;
	private Div content; // the white page in it
	private Div row; // row of half width boxes
	private Label activeLabel;
	private Timer timer;
	private Section active;

	/** the windows of the page, with {@link #part}, {@link #arrow}, {@link #window} and {@link #halfWindow} */
	protected abstract void define();

	/**
	 * false (default, CM / CS pages): all windows are loaded one after the other at the start. true (big pages, e.g. CU with 22 windows of about
	 * 3 s each): a box loads its window only when it comes near the screen or a button fills it, so the server is not busy for a minute and
	 * a button of the first box answers at once.
	 */
	protected boolean loadWhenShown() {
		return false;
	}

	/** browser event: a box came near the screen (only with loadWhenShown) */
	private static final String ON_LESCO_VISIBLE = "onLescoVisibleSection";
	private long wantSeq;

	/** heading over the next boxes */
	protected void part(String text) {
		row = null;
		content.appendChild(line("lesco-tp-part", text));
	}

	/** line between two boxes: what leads from one to the other */
	protected void arrow(String text) {
		row = null;
		content.appendChild(line("lesco-tp-arrow", "↓ " + text));
	}

	/** last line of the page */
	protected void end(String text) {
		row = null;
		content.appendChild(line("lesco-tp-end", text));
	}

	/** box over the full width; tabTitles = titles of the tabs in their order */
	protected void window(int windowId, String title, String hint, String... tabTitles) {
		row = null;
		content.appendChild(box(windowId, title, hint, tabTitles));
	}

	/**
	 * Box over the full width for a window that only a button of another box fills (e.g. Bill Installment, filled by the panel): it starts
	 * without a record, also when its first table still holds old helper rows. Otherwise such a window would open with an old record and put
	 * the cursor in its first field, which scrolls the page down to it.
	 */
	protected void filledWindow(int windowId, String title, String hint, String... tabTitles) {
		window(windowId, title, hint, tabTitles);
		sections.get(sections.size() - 1).startEmpty = true;
	}

	/** box of half the width, two of them stand side by side (for the windows with one small tab) */
	protected void halfWindow(int windowId, String title, String hint, String... tabTitles) {
		if (row == null) {
			row = new Div();
			row.setSclass("lesco-tp-row");
			content.appendChild(row);
		}
		row.appendChild(box(windowId, title, hint, tabTitles));
	}

	/**
	 * Box over the full width right below the box defined last (its "owner"). It starts empty (no window is loaded) and shows the window that a
	 * button of the owner box opens (e.g. View Detail of a queue), so the work goes on below the button instead of in a box higher up. A Submit
	 * that closes the window empties the box again.
	 */
	protected void viewer(String title, String emptyText) {
		int owner = sections.size() - 1;
		row = null;
		content.appendChild(box(0, title, null, new String[0]));
		Section s = sections.get(sections.size() - 1);
		s.viewerOf = owner;
		s.opened = true; // nothing to load at the start
		s.emptyText = emptyText;
		showEmpty(s);
	}

	/** title and tab titles of a window that has no box of its own but can be shown in a viewer box */
	protected void titles(int windowId, String title, String... tabTitles) {
		String[] t = new String[tabTitles.length + 1];
		t[0] = title;
		System.arraycopy(tabTitles, 0, t, 1, tabTitles.length);
		windowTitles.put(windowId, t);
	}

	/** viewer box without window */
	private static void showEmpty(Section s) {
		s.body.getChildren().clear();
		Label empty = new Label(s.emptyText);
		empty.setStyle("color:#56677a;font-size:13px;");
		s.body.appendChild(empty);
		s.windowId = 0;
		s.tabTitles = new String[0];
		s.titleLabel.setValue(s.title);
	}

	/** box that shows windowId when a button of box caller opens it: the viewer box of caller, else the box of the window */
	/**
	 * false (default): a window opened by a button goes to the viewer box of the clicked box (if it has one). true: it goes to the window's
	 * own box (e.g. CU: the queue's "Connection Activation" fills box 14 New Connection Activation instead of the viewer)
	 */
	protected boolean ownBoxFirst(int windowId) {
		return false;
	}

	/**
	 * false (default, CM / CS pages): the browser tells the server the clicked box only when it is another box than the last one. true (CU): a
	 * button click always tells it too, just before the button's own request. The CU code opens its windows without saying where the button was
	 * clicked, so the page must be sure which box that was (24-28 Dec: the server still had box 1 while the user clicked View Details in box 17,
	 * and the window opened in a new tab).
	 */
	protected boolean syncActiveOnButton() {
		return false;
	}

	/** false (default, CM / CS): every message of the active box pops up. true (CU): the "Data requeried" message does not pop up */
	protected boolean noRefreshPopup() {
		return false;
	}

	/**
	 * false (default, CM / CS and all normal windows): ZK unchanged. true (CU): a CLOSED dropdown (ZK Combobox) inside this page skips ZK's
	 * popup measuring after every server response. 28 Dec Chrome trace: ZK's Combobox.onResponse runs fixPopupDimension_ and
	 * _checkPopupSpaceAndPosition for every combobox on the page, open or not, after each response; with ~52 dropdowns in the loaded boxes each
	 * response forced ~6 s of page layout, so typing / pasting in box 1 froze after a panel button had loaded another box (F5 helped). A skipped
	 * dropdown remembers it and runs ZK's own fixPopupDimension_ once when it opens; an open dropdown works exactly as before.
	 */
	protected boolean fastCombos() {
		return false;
	}

	/** see {@link #fastCombos()}; installed once per browser page, acts only on dropdowns inside an element with data-lesco-fastcombo */
	private static final String FAST_COMBO_JS = "zk.load('zul.inp',function(){var p=zul.inp.Combobox.prototype;if(p.lescoFast)return;p.lescoFast=1;"
			+ "var r=p.onResponse,o=p.open;"
			+ "p.onResponse=function(){var n=this.$n();if(!this.isOpen()&&n&&n.closest&&n.closest('[data-lesco-fastcombo]')){this.lescoSkip=1;return;}"
			+ "return r.apply(this,arguments);};"
			+ "p.open=function(){var x=o.apply(this,arguments);if(this.lescoSkip&&this.isOpen()){this.lescoSkip=0;try{this.fixPopupDimension_();}catch(e){}}"
			+ "return x;};});";

	private Section target(Section caller, int windowId) {
		if (ownBoxFirst(windowId)) {
			Section own = find(windowId);
			if (own != null && own.viewerOf < 0)
				return own;
		}
		for (Section s : sections) {
			if (s.viewerOf >= 0 && s.viewerOf == caller.index)
				return s;
		}
		return find(windowId);
	}

	private static Div line(String sclass, String text) {
		Div div = new Div();
		div.setSclass(sclass);
		div.appendChild(new Label(text));
		return div;
	}

	private Div box(int windowId, String title, String hint, String[] tabTitles) {
		Section s = new Section();
		s.index = sections.size();
		s.windowId = windowId;
		s.title = title;
		s.tabTitles = tabTitles;
		s.box = new Div();
		s.box.setSclass("lesco-tp-section");
		s.box.setClientAttribute("data-lesco-section", String.valueOf(s.index));
		Div head = new Div();
		head.setSclass("lesco-tp-head");
		s.head = head;
		Label no = new Label(String.valueOf(s.index + 1));
		no.setSclass("lesco-tp-no");
		head.appendChild(no);
		s.titleLabel = new Label(title);
		head.appendChild(s.titleLabel);
		if (windowId > 0 && !windowTitles.containsKey(windowId))
			titles(windowId, title, tabTitles);
		if (hint != null) {
			Label h = new Label(hint);
			h.setSclass("lesco-tp-hint");
			head.appendChild(h);
		}
		s.box.appendChild(head);
		s.body = newBody();
		Label wait = new Label(loadWhenShown() && s.index > 0 ? "Loads when you scroll here ..." : "Loading ...");
		if (loadWhenShown())
			wait.setSclass("lesco-tp-wait"); // the page asks again for a box on the screen that still shows this text (see chk)
		s.body.appendChild(wait);
		if (loadWhenShown() && windowId > 0)
			s.body.setStyle("min-height:600px;"); // a box not loaded yet is about as high as a window, so only the boxes near the screen load
		s.box.appendChild(s.body);
		s.north = new SpaceDiv();
		s.north.setVisible(false);
		norths.appendChild(s.north);
		sections.add(s);
		return s.box;
	}

	private static Div newBody() {
		Div body = new SpaceDiv();
		body.setSclass("lesco-tp-cv");
		return body;
	}

	@Override
	protected void initForm() {
		setContentStyle("position: static; padding: 0; overflow: visible;"); // the page fills the whole tab
		Style style = new Style();
		style.setContent(CSS);
		appendChild(style);
		Div root = new Div();
		root.setSclass("lesco-tp-root");
		appendChild(root);
		norths = new Div();
		norths.setSclass("lesco-tp-norths");
		root.appendChild(norths);
		Div bar = new Div();
		bar.setSclass("lesco-tp-bar");
		Label name = new Label(getFormName() == null ? "Testing Window" : getFormName());
		name.setSclass("lesco-tp-name");
		bar.appendChild(name);
		for (String action : new String[] { "Save", "New", "Refresh", "Find" }) {
			Button button = new Button(action);
			button.addEventListener(Events.ON_CLICK, e -> onTool(action, button));
			bar.appendChild(button);
		}
		activeLabel = new Label("");
		bar.appendChild(activeLabel);
		scroll = new Div();
		scroll.setSclass("lesco-tp-scroll");
		if (fastCombos()) {
			scroll.setClientAttribute("data-lesco-fastcombo", "1");
			Clients.evalJavaScript(FAST_COMBO_JS);
		}
		root.appendChild(scroll);
		content = new Div();
		content.setSclass("lesco-tp-page");
		scroll.appendChild(content);
		content.appendChild(bar);
		define();
		attachNewLayouts();
		activate(sections.get(0));
		PAGES.add(this);

		// the toolbar follows the mouse; the event is sent before the click itself, so it is handled first
		// The page moves only when the user moves it: wheel / keys / touch (for 1.2 s), mouse button down (scrollbar, click in a field), or
		// a button that opens a box (goTo sets lescoGoTo). Any other scroll is undone at once: a window that puts the cursor in its first field
		// while it loads, or the browser giving the focus back to such a field when a process dialog closes. Such a focus in another box
		// than the active one is also taken away again, so typing never goes into a box the user does not see.
		scroll.setWidgetListener("onBind", "var w=this,n=this.$n();if(!n||n.lescoOn)return;n.lescoOn=true;n.lescoTop=0;n.lescoUser=0;"
				+ "var u=function(){n.lescoUser=Date.now();};"
				+ "var mine=function(){return n.lescoDown||Date.now()-n.lescoUser<1200;};"
				+ "n.addEventListener('wheel',u,{passive:true});n.addEventListener('touchstart',u,{passive:true});"
				+ "n.addEventListener('touchmove',u,{passive:true});n.addEventListener('keydown',u,true);"
				+ "document.addEventListener('mouseup',function(){n.lescoDown=false;},true);"
				+ "n.addEventListener('scroll',function(){if(mine()){n.lescoTop=n.scrollTop;if(n.lescoSetAnc)n.lescoSetAnc();return;}"
				+ "if(n.lescoHold&&n.lescoHold())return;if(n.scrollTop!==n.lescoTop)n.scrollTop=n.lescoTop;},{passive:true});"
				+ "n.addEventListener('focusin',function(e){if(mine())return;var s=e.target.closest?e.target.closest('.lesco-tp-section'):null;"
				+ "if(s&&s.getAttribute('data-lesco-section')!==(n.lescoActive||'0')){try{e.target.blur();}catch(x){}}},true);"
				+ "n.addEventListener('mousedown',function(e){n.lescoDown=true;n.lescoTouched=true;var s=e.target.closest('.lesco-tp-section');if(!s)return;"
				+ "var i=s.getAttribute('data-lesco-section');if(i===n.lescoActive"
				+ (syncActiveOnButton() ? "&&!e.target.closest('button,.z-button')" : "") + ")return;n.lescoActive=i;"
				+ "zAu.send(new zk.Event(w,'" + ON_LESCO_ACTIVE + "',{i:i},{toServer:true}));},true);"
				// loadWhenShown:
				// 1. the boxes really on the screen (at least 120 px of them) are sent to the server when the scrolling stops (0.5 s) and every 1.5 s
				//    if they changed; the server loads only those, so boxes passed on the way are not loaded and do not keep the server busy
				// 2. the view is held on the box the user looks at (the first box whose top is on the screen): a box above it that loads and
				//    gets higher would push it away (browser scroll anchoring is switched off, the page does it itself)
				+ (!loadWhenShown() ? "" : "setTimeout(function(){if(n.lescoChk)return;n.style.overflowAnchor='none';"
						+ "var sec=function(i){return n.querySelector('.lesco-tp-section[data-lesco-section=\"'+i+'\"]');};"
						// anchor: the first box whose top is on the screen, else the box that fills the screen
						+ "n.lescoSetAnc=function(){var nr=n.getBoundingClientRect(),a=null,c=null;n.querySelectorAll('.lesco-tp-section').forEach(function(b){"
						+ "var r=b.getBoundingClientRect();if(r.height<=0)return;if(!a&&r.top>=nr.top-1&&r.top<nr.bottom)a=b;if(!c&&r.bottom>nr.top)c=b;});"
						+ "var best=a||c;n.lescoAnc=best?best.getAttribute('data-lesco-section'):null;if(best)n.lescoAncOff=best.getBoundingClientRect().top-nr.top;};"
						+ "n.lescoHold=function(){if(n.lescoAnc==null)return false;var b=sec(n.lescoAnc);if(!b)return false;"
						+ "var d=b.getBoundingClientRect().top-n.getBoundingClientRect().top-n.lescoAncOff;if(Math.abs(d)>=1)n.scrollTop=n.scrollTop+d;"
						+ "n.lescoTop=n.scrollTop;return true;};"
						+ "if(window.ResizeObserver)new ResizeObserver(function(){if(!n.lescoDown)n.lescoHold();}).observe(n.firstElementChild||n);"
						// 28 Dec: only the box in the middle of the screen (or a box that fits on the screen) counts; with "120 px on the screen" two
						// boxes loaded at once (~3 s each) and the user's clicks in the box they work in waited for them
						+ "var last='';var chk=function(){if(!document.body.contains(n)){clearInterval(n.lescoIv);return;}var nr=n.getBoundingClientRect(),v=[],pend=false;"
						+ "var mid=(nr.top+nr.bottom)/2;n.querySelectorAll('.lesco-tp-section').forEach(function(b){var r=b.getBoundingClientRect();"
						+ "if(r.height>0&&((r.top<=mid&&r.bottom>mid)||(r.top>=nr.top&&r.bottom<=nr.bottom))){v.push(b.getAttribute('data-lesco-section'));"
						+ "if(b.querySelector('.lesco-tp-wait'))pend=true;}});"
						// 28 Dec: a box on the screen that is still not loaded is asked for again every 1.5 s (a lost request no longer leaves it empty)
						+ "var s=v.join(',');if(s===last&&!pend)return;last=s;zAu.send(new zk.Event(w,'" + ON_LESCO_VISIBLE + "',{v:s},{toServer:true}));};"
						+ "n.lescoChk=chk;n.addEventListener('scroll',function(){clearTimeout(n.lescoSt);n.lescoSt=setTimeout(chk,500);},{passive:true});"
						+ "n.lescoIv=setInterval(chk,1500);chk();},0);"));
		if (loadWhenShown()) {
			scroll.addEventListener(ON_LESCO_VISIBLE, e -> {
				if (!(e.getData() instanceof Map))
					return;
				// the boxes on the screen now: only these are loaded; a box that left the screen before it was loaded waits again
				java.util.Set<Integer> shown = new java.util.HashSet<>();
				for (String part : String.valueOf(((Map<?, ?>) e.getData()).get("v")).split(",")) {
					try {
						shown.add(Integer.valueOf(part.trim()));
					} catch (NumberFormatException ex) {
						// empty list
					}
				}
				boolean any = false;
				for (Section s : sections) {
					if (s.opened)
						continue;
					boolean now = shown.contains(s.index);
					if (now && !s.wanted)
						s.wantedAt = ++wantSeq;
					s.wanted = now;
					any |= now;
				}
				if (any)
					restartTimer();
			});
		}
		scroll.addEventListener(ON_LESCO_ACTIVE, e -> {
			if (e.getData() instanceof Map) {
				int i = Integer.parseInt(String.valueOf(((Map<?, ?>) e.getData()).get("i")));
				if (i >= 0 && i < sections.size()) {
					Section s = sections.get(i);
					activate(s);
					if (loadWhenShown() && !s.opened) { // a click in a box not loaded yet: that box loads next
						s.wanted = true;
						s.wantedAt = ++wantSeq;
						restartTimer();
					}
				}
			}
		});

		// one window after the other, so the first box can be used at once
		timer = new Timer(200);
		timer.setRepeats(true);
		timer.addEventListener(Events.ON_TIMER, e -> onTimer());
		appendChild(timer);
	}

	/**
	 * loadWhenShown (CU) only: a box is wanted. The timer is started again even when the server thinks it is running: 28 Dec the browser's timer
	 * had stopped while the server still had it running, so a box on the screen never loaded until F5. stop + start in one request sends
	 * "running" to the browser again.
	 */
	private void restartTimer() {
		if (timer == null)
			return;
		if (timer.isRunning())
			timer.stop();
		timer.start();
	}

	/** finishes the view of the windows opened before, then opens the next one; stops when all is done */
	private void onTimer() {
		boolean waiting = false;
		for (Section s : sections) {
			if (s.checks > 0) {
				finishView(s);
				waiting |= s.checks > 0;
			}
		}
		// loadWhenShown: a box that is still being finished (e.g. just filled by a button) comes first; the next window (about 3 s) waits
		if (loadWhenShown() && waiting) {
			keepAtTop();
			return;
		}
		// default: the first box not opened yet; loadWhenShown: box 1 first, then the box asked for last (the one the user looks at now)
		Section next = null;
		for (Section s : sections) {
			if (s.opened)
				continue;
			if (!loadWhenShown() || s.index == 0) {
				next = s;
				break;
			}
			if (s.wanted && (next == null || s.wantedAt > next.wantedAt))
				next = s;
		}
		if (next != null) {
			open(next, startQuery(next), null);
			keepAtTop();
			return;
		}
		keepAtTop();
		if (!waiting) {
			timer.stop();
			popupMessages(true);
		}
	}

	/** a window that gets its data puts the cursor in its first field, which would scroll the page down */
	private void keepAtTop() {
		Clients.evalJavaScript("(function(){var f=function(){var n=document.getElementById('" + scroll.getUuid()
				+ "');if(n&&!n.lescoTouched&&!n.lescoGoTo&&!n.lescoUser){n.scrollTop=0;n.lescoTop=0;}};f();setTimeout(f,300);setTimeout(f,900);})();");
	}

	/**
	 * How a window starts in the page. A first tab without new records (e.g. MR Keypunch) starts empty: a button of another box fills it, so
	 * nobody works on an old record by mistake. Other windows start as from the menu, with a new record if the menu would ask to find one.
	 */
	private static MQuery startQuery(Section s) {
		if (!s.startEmpty)
			return startQuery(s.windowId);
		String table = DB.getSQLValueStringEx(null, "SELECT * FROM (SELECT tb.TableName FROM AD_Tab t JOIN AD_Table tb ON tb.AD_Table_ID = t.AD_Table_ID "
				+ "WHERE t.AD_Window_ID = ? AND t.IsActive = 'Y' ORDER BY t.SeqNo) WHERE ROWNUM = 1", s.windowId);
		return table == null ? null : MQuery.getNoRecordQuery(table, false);
	}

	private static MQuery startQuery(int windowId) {
		List<Object> tab = DB.getSQLValueObjectsEx(null, "SELECT * FROM (SELECT tb.TableName, t.IsInsertRecord, t.IsReadOnly FROM AD_Tab t "
				+ "JOIN AD_Table tb ON tb.AD_Table_ID = t.AD_Table_ID WHERE t.AD_Window_ID = ? AND t.IsActive = 'Y' ORDER BY t.SeqNo) "
				+ "WHERE ROWNUM = 1", windowId);
		if (tab == null || tab.size() < 3)
			return null;
		String table = tab.get(0).toString();
		if (!"Y".equals(tab.get(1)) || "Y".equals(tab.get(2)))
			return MQuery.getNoRecordQuery(table, false);
		int count = DB.getSQLValueEx(null, "SELECT COUNT(*) FROM " + table + " WHERE ROWNUM <= " + (MAX_RECORDS_ON_OPEN + 1));
		return count > 0 && count <= MAX_RECORDS_ON_OPEN ? null : MQuery.getNoRecordQuery(table, true);
	}

	/** (again) opens the window of a box; the old one is thrown away, like closing its tab */
	private void open(Section s, MQuery query, Callback<ADWindow> callback) {
		s.opened = true;
		drop(s);
		Div body = newBody();
		s.box.appendChild(body);
		s.body = body;
		try {
			EmbeddedWindow window = new EmbeddedWindow(this, s, query);
			s.window = window;
			if (window.createPart(body) == null)
				throw new IllegalStateException("Window was not opened");
			// the toolbar goes to the top of the page (its shortcut keys work for the active box only)
			ADWindowContent content = window.getADWindowContent();
			Component north = content.getToolbar();
			while (north != null && !(north instanceof HtmlBasedComponent && ((HtmlBasedComponent) north).getSclass() != null
					&& ((HtmlBasedComponent) north).getSclass().contains("adwindow-north")))
				north = north.getParent();
			if (north != null) {
				s.north.setAttribute(ADWindow.AD_WINDOW_ATTRIBUTE_KEY, window);
				s.north.appendChild(north);
			}
			s.checks = 15;
			finishView(s);
			if (callback != null)
				callback.onCallback(window);
		} catch (Exception e) {
			log.log(Level.SEVERE, "Testing page: window " + s.windowId + " " + s.title, e);
			drop(s);
			s.body.appendChild(new Label("This window could not be opened: " + e.getLocalizedMessage()));
			s.box.appendChild(s.body);
		}
		if (timer != null && !timer.isRunning())
			timer.start();
	}

	private static void drop(Section s) {
		s.checks = 0;
		s.host.groups.clear(); // new layout: the boxes of the old window go with it (the new window starts with its boxes closed)
		s.host.sync();
		s.north.getChildren().clear();
		s.north.removeAttribute(ADWindow.AD_WINDOW_ATTRIBUTE_KEY);
		s.body.detach();
		s.body.getChildren().clear();
		if (s.window != null) {
			SessionManager.getAppDesktop().unregisterWindow(s.window.getADWindowContent().getWindowNo());
			s.window = null;
		}
	}

	/** the window must be in Consolidated View; a window with one tab has no such view, its fields are put in the same layout here */
	private static void finishView(Section s) {
		s.checks--;
		if (s.window == null) {
			s.checks = 0;
			return;
		}
		ADWindowContent content = s.window.getADWindowContent();
		if (s.tabTitles.length == 1) {
			if (showSingleTab(content))
				s.checks = 0;
		} else if (content.getToolbar().isConsolidatedView() && hasCvLayout(content.getComponent())) {
			s.checks = 0;
		} else if (s.checks <= 5) { // the window did not switch by itself (its event got lost or its default is Tab View)
			// also when the toolbar says Consolidated View but the layout was never built (a switch broken off half way): the page hides
			// a window without that layout, the box would stay an empty frame
			log.warning("Testing page: box " + (s.index + 1) + " " + s.title + " (window " + s.windowId + ") switched to Consolidated View by the page"
					+ (content.getToolbar().isConsolidatedView() ? " again (layout was missing)" : ""));
			content.getComponent().setVisible(true);
			if (content.getToolbar().isConsolidatedView())
				content.onViewModeChange(false);
			content.getToolbar().selectViewMode(true);
			content.onViewModeChange(true);
			s.checks = 0;
		}
		if (s.checks == 0)
			joinButtonRows(content.getComponent());
	}

	/** the first section of the Consolidated View (see DetailPane.setConsolidatedMode) for a window without detail tabs */
	private static boolean showSingleTab(ADWindowContent content) {
		IADTabpanel panel = content.getADTab().getSelectedTabpanel();
		if (!(panel instanceof ADTabpanel))
			return false;
		ADTabpanel tab = (ADTabpanel) panel;
		Component form = tab.getFormContentDiv();
		if (form == null)
			return false;
		tab.createUI();
		tab.dynamicDisplay(0);
		content.getComponent().setVisible(true);
		Vlayout layout = new Vlayout();
		layout.setSpacing("0");
		layout.setSclass("lesco-cv-layout");
		tab.appendChild(layout);
		tab.setFormContainerVisible(false);
		if (form instanceof HtmlBasedComponent)
			((HtmlBasedComponent) form).setVflex(null);
		form.detach();
		layout.appendChild(form);
		tab.enterConsolidated3ColLayout();
		tab.setConsolidatedReadOnly(true);
		return true;
	}

	/** true = the Consolidated View layout (sclass lesco-cv-layout) is in the window */
	private static boolean hasCvLayout(Component c) {
		if (c instanceof HtmlBasedComponent && ((HtmlBasedComponent) c).getSclass() != null
				&& ((HtmlBasedComponent) c).getSclass().contains("lesco-cv-layout"))
			return true;
		for (Component child : c.getChildren()) {
			if (hasCvLayout(child))
				return true;
		}
		return false;
	}

	/** all buttons of a tab in one row (the row stands below the fields, see CSS) */
	private static void joinButtonRows(Component parent) {
		Component first = null;
		for (Component child : new ArrayList<Component>(parent.getChildren())) {
			String sclass = child instanceof HtmlBasedComponent ? ((HtmlBasedComponent) child).getSclass() : null;
			if (sclass == null || !sclass.contains("consolidated-button-row")) {
				if (child instanceof Div || child instanceof Vlayout)
					joinButtonRows(child);
			} else if (first == null) {
				first = child;
			} else {
				for (Component button : new ArrayList<Component>(child.getChildren()))
					first.appendChild(button);
				child.detach();
			}
		}
	}

	/** button of the toolbar: does what the same button of the window does; not possible = that button is disabled now */
	private void onTool(String action, Button source) {
		ADWindowContent window = active == null || active.window == null ? null : active.window.getADWindowContent();
		ToolBarButton button = window == null ? null : window.getToolbar().getButton(action);
		if (button == null || button.isDisabled()) {
			Clients.showNotification(action + " is not possible in box " + (active.index + 1) + " (" + active.title + ") now.", "info", source,
					"after_start", 2500, true);
			return;
		}
		if ("Save".equals(action))
			window.onSave();
		else if ("New".equals(action))
			window.onNew();
		else if ("Refresh".equals(action))
			window.onRefresh();
		else
			window.onFind();
	}

	/** the status line is not shown, so the messages of the active box pop up (not while the boxes are opened) */
	private void popupMessages(boolean on) {
		for (Section s : sections) {
			if (s.window != null && s.window.getADWindowContent().getStatusBar() != null) {
				s.window.getADWindowContent().getStatusBar().setLescoAlwaysPopup(on && s == active);
				s.window.getADWindowContent().getStatusBar().setLescoNoRefreshPopup(noRefreshPopup());
			}
		}
	}

	private void activate(Section s) {
		active = s;
		for (Section other : sections) {
			if (other.north.isVisible() != (other == s))
				other.north.setVisible(other == s);
		}
		activeLabel.setValue("One toolbar. It works on the box you clicked last: " + (s.index + 1) + " " + s.title);
		popupMessages(timer != null && !timer.isRunning());
	}

	/** makes the box active and scrolls to it */
	private void goTo(Section s) {
		activate(s);
		// the box becomes the active one at once; the page jumps to it and that place is kept (lescoTop): a later scroll that is not the
		// user's, e.g. the browser giving the focus back to the clicked button when the process dialog closes, is undone (see initForm)
		Clients.evalJavaScript("(function(){var n0=document.getElementById('" + scroll.getUuid() + "');if(n0){n0.lescoTouched=true;n0.lescoGoTo=1;"
				+ "n0.lescoActive='" + s.index + "';}var f=function(){var n=document.getElementById('" + scroll.getUuid() + "'),b=document.getElementById('"
				+ s.box.getUuid() + "');if(!n||!b)return;var t=Math.max(0,Math.round(n.scrollTop+b.getBoundingClientRect().top-n.getBoundingClientRect().top"
				+ "-(n.querySelector('.lesco-tp-bar')||{offsetHeight:0}).offsetHeight-6));n.lescoTop=t;n.scrollTop=t;if(n.lescoSetAnc)n.lescoSetAnc();};"
				+ "setTimeout(f,200);setTimeout(f,1500);})();");
	}

	private Section find(int windowId) {
		for (Section s : sections) {
			if (s.windowId == windowId)
				return s;
		}
		return null;
	}

	/** the testing page that is shown in the browser tab of the current request (its desktop tab is the selected one), null = none */
	private static LescoTestingPage shownPage() {
		org.zkoss.zk.ui.Execution exec = org.zkoss.zk.ui.Executions.getCurrent();
		org.zkoss.zk.ui.Desktop desktop = exec == null ? null : exec.getDesktop();
		if (desktop == null)
			return null;
		synchronized (PAGES) {
			for (LescoTestingPage p : PAGES) {
				if (p.getDesktop() == desktop && p.active != null && LayoutUtils.isReallyVisible(p))
					return p;
			}
		}
		return null;
	}

	private static EmbeddedWindow embedded(int windowNo) {
		ADWindow window = windowNo > 0 && SessionManager.getAppDesktop() != null ? ADWindow.get(windowNo) : null;
		return window instanceof EmbeddedWindow ? (EmbeddedWindow) window : null;
	}

	/**
	 * A button of window callerWindowNo opens window windowId (Compiere StartWindowFromProcess): if both are boxes of one testing page, the box is
	 * filled and shown. UI thread.
	 * @return false = no testing page, open the window in its own tab as always
	 */
	public static boolean openInPage(int callerWindowNo, int windowId, MQuery query, Callback<ADWindow> callback) {
		EmbeddedWindow caller = embedded(callerWindowNo);
		LescoTestingPage callerPage = caller == null ? null : caller.page;
		Section callerSection = caller == null ? null : caller.section;
		if (caller == null && callerWindowNo <= 0) {
			// the button did not say where it was clicked (e.g. the Customer Updates code opens its windows without the ProcessInfo): the
			// testing page the user is looking at, box clicked last. A testing page in a tab that is not shown is never used.
			callerPage = shownPage();
			callerSection = callerPage == null ? null : callerPage.active;
		}
		Section target = callerSection == null ? null : callerPage.target(callerSection, windowId);
		if (target == null)
			return false;
		final LescoTestingPage page = callerPage;
		final int from = callerSection.index;
		Callback<Boolean> open = ok -> {
			if (!Boolean.TRUE.equals(ok))
				return;
			if (target.viewerOf >= 0) { // the viewer box now shows this window
				String[] t = page.windowTitles.get(windowId);
				target.windowId = windowId;
				target.tabTitles = t == null ? new String[0] : java.util.Arrays.copyOfRange(t, 1, t.length);
				target.titleLabel.setValue(target.title + ": " + (t == null ? "window " + windowId : t[0]));
			}
			target.openedBy = from;
			page.lastOpened = target;
			page.lastOpenedAt = System.currentTimeMillis();
			page.open(target, query, callback);
			page.goTo(target);
		};
		if (target.window != null)
			target.window.getADWindowContent().onExit(open); // asks first if the box has unsaved changes
		else
			open.onCallback(Boolean.TRUE);
		return true;
	}

	/**
	 * A button closes its own window (Compiere setCloseWindow): in a testing page its box becomes empty and the page goes back to the box it was
	 * opened from. UI thread.
	 * @return false = no testing page, close the window as always
	 */
	public static boolean closeSection(int windowNo) {
		EmbeddedWindow window = embedded(windowNo);
		if (window == null)
			return false;
		LescoTestingPage page = window.page;
		Section back = page.sections.get(window.section.openedBy);
		// a Submit that also opened the next box from this one a moment ago (e.g. New Connection Application -> Connection Activation):
		// the page stays on that next box instead of going back up
		Section next = page.lastOpened;
		boolean stayOnNext = next != null && next != window.section && next.openedBy == window.section.index
				&& System.currentTimeMillis() - page.lastOpenedAt < 5000;
		if (window.section.viewerOf >= 0) { // a viewer box becomes empty again
			drop(window.section);
			window.section.box.appendChild(window.section.body);
			showEmpty(window.section);
		} else
			page.open(window.section, startQuery(window.section), null);
		if (stayOnNext) {
			page.goTo(next);
			return true;
		}
		if (back != window.section && back.window != null)
			back.window.getADWindowContent().onRefresh(true, false);
		page.goTo(back);
		return true;
	}

	// ===== UI plan, approved by Sir 1 Jan 2027 (D:\lesco_fixes\new_ui\cs_panel_layout\IDEA_C_REVISED.html): new box layout =====
	// Only the LOOK changes: the same field and button components of the real window are moved into named boxes (as Consolidated View
	// already moves them), so every callout, display logic, button and process works as before. A closed box only hides its fields.

	/** AD_SysConfig switch of the new box layout: N = the old look of the box (no row = Y) */
	private static final String NEW_LAYOUT_SWITCH = "LESCO_UI_CS_NEW_LAYOUT";

	/**
	 * New box layout for the window of a box, defined in {@link #define()} right after the window, e.g. box 1 of the CS page: the fields of a
	 * tab in named boxes (label above the box, several per row), a table in a box that opens / closes, and a tab whose buttons stay at the
	 * bottom of the screen. Switched off by {@link #NEW_LAYOUT_SWITCH}: then nothing of it is used.
	 * @return the layout to fill (never null)
	 */
	protected NewLayout newLayout(int windowId) {
		NewLayout l = new NewLayout(windowId);
		if (org.compiere.model.MSysConfig.getBooleanValue(NEW_LAYOUT_SWITCH, true, Env.getAD_Client_ID(Env.getCtx())))
			layouts.put(windowId, l); // switched off: not kept, every box keeps the old look
		return l;
	}

	/** new layout of every window of the page, by AD_Window_ID (also windows shown only in a viewer box, e.g. CP-52 (view)) */
	private final Map<Integer, NewLayout> layouts = new HashMap<>();

	/**
	 * after define(): a box whose window has a new layout, and every viewer box once the page has any new layout (it can show such a window),
	 * gets the look of the new layout and the "show / hide all boxes" icon
	 */
	private void attachNewLayouts() {
		if (layouts.isEmpty())
			return;
		for (Section s : sections) {
			if (s.viewerOf >= 0 || layouts.containsKey(s.windowId))
				attachNewLayout(s);
		}
	}

	private static void attachNewLayout(Section s) {
		LayoutUtils.addSclass("lesco-nl", s.box);
		Button all = new Button();
		all.setSclass("lesco-nl-all");
		s.host.allButton = all;
		s.host.sync();
		all.addEventListener(Events.ON_CLICK, e -> s.host.toggleAll());
		s.head.appendChild(all);
	}

	/**
	 * the boxes that open / close of one window and its "show / hide all boxes" icon: a box of a testing page (icon in its title line) or a
	 * normal window (icon in the window toolbar, see ADWindowToolbar)
	 */
	static final class LayoutHost {
		HtmlBasedComponent allButton;
		final List<GroupBox> groups = new ArrayList<>();

		/** the icon: opens all boxes if one is closed, else closes all */
		void toggleAll() {
			boolean anyClosed = false;
			for (GroupBox g : groups)
				anyClosed |= g.spec.collapsible && !g.open;
			for (GroupBox g : groups) {
				if (g.spec.collapsible)
					g.setOpen(anyClosed);
			}
			sync();
		}

		/**
		 * icon of the "show / hide all boxes" button, as in IDEA_C_REVISED.html (drawn by the CSS): arrows out = show all (some box is
		 * closed), arrows in = hide all
		 */
		void sync() {
			if (allButton == null)
				return;
			boolean allOpen = false;
			for (GroupBox g : groups) {
				if (g.spec.collapsible) {
					allOpen = g.open;
					if (!g.open)
						break;
				}
			}
			if (allOpen)
				LayoutUtils.addSclass("lesco-nl-all-open", allButton);
			else
				LayoutUtils.removeSclass("lesco-nl-all-open", allButton);
			allButton.setTooltiptext(allOpen ? "Hide all boxes" : "Show all boxes");
		}
	}

	/** one named box of the new layout: fields of a form tab, or the table of a tab */
	public static final class LayoutGroup {
		final int tabNo;
		final String title;
		final boolean collapsible; // false = always open (e.g. Customer); true = closed at the start, a click on the title opens it
		final String[] peek; // shown in the title of a closed box: pairs text, column ("" text = value only); table: {one, many}
		final boolean table; // true = the box holds the table of the tab
		final List<String> columns = new ArrayList<>();
		/** a box that opens / closes but is OPEN at the start (Sir, 1 Jan 2027: the first box, e.g. Customer; the icon closes it too) */
		boolean startOpen;

		LayoutGroup(int tabNo, String title, boolean collapsible, String[] peek, boolean table) {
			this.tabNo = tabNo;
			this.title = title;
			this.collapsible = collapsible;
			this.peek = peek;
			this.table = table;
		}

		/** column names of the fields in this box, in their order */
		public List<String> getColumns() {
			return columns;
		}
	}

	/** see {@link LescoTestingPage#newLayout(int)} */
	public static final class NewLayout {
		final int windowId;
		int columns = 6;
		final List<LayoutGroup> groups = new ArrayList<>();
		final Map<Integer, LayoutGroup> tables = new HashMap<>();
		final java.util.Set<String> wide = new java.util.HashSet<>();
		final java.util.Set<String> hidden = new java.util.HashSet<>();
		final java.util.Set<Integer> bars = new java.util.HashSet<>();
		final java.util.Set<Integer> lines = new java.util.HashSet<>();
		final Map<Integer, LayoutGroup> autoGroups = new HashMap<>();
		final Map<Integer, LayoutGroup> autoTables = new HashMap<>();
		String[] titles = new String[0];
		boolean compact;

		NewLayout(int windowId) {
			this.windowId = windowId;
		}

		/** fields per row in the boxes (default 6) */
		public NewLayout columns(int n) {
			columns = Math.max(1, Math.min(n, 8));
			return this;
		}

		/**
		 * a box of fields of tab tabNo (0 = first tab)
		 * @param collapsible false = always open; true = closed at the start
		 * @param peek title of the closed box: pairs text, column name (e.g. "Tariff", "TARIFF"); null = none
		 */
		public NewLayout group(int tabNo, String title, boolean collapsible, String[] peek, String... columnNames) {
			LayoutGroup g = new LayoutGroup(tabNo, title, collapsible, peek, false);
			for (String c : columnNames)
				g.columns.add(c.toUpperCase());
			groups.add(g);
			return this;
		}

		/**
		 * a box of fields that is OPEN at the start but can be closed (title click or the "show / hide all boxes" icon), e.g. the first box
		 * Customer (Sir, 1 Jan 2027)
		 */
		public NewLayout openGroup(int tabNo, String title, String[] peek, String... columnNames) {
			group(tabNo, title, true, peek, columnNames);
			groups.get(groups.size() - 1).startOpen = true;
			return this;
		}

		/** fields that take two places of a row (long values, e.g. Name, Address) */
		public NewLayout wide(String... columnNames) {
			for (String c : columnNames)
				wide.add(c.toUpperCase());
			return this;
		}

		/** fields not shown on this page (e.g. the record ID), in every tab of the window; the field still works in the background */
		public NewLayout hide(String... columnNames) {
			for (String c : columnNames)
				hidden.add(c.toUpperCase());
			return this;
		}

		/** fields and buttons of tab tabNo in one line (e.g. Find Customer: Customer ID, Reference No, Details, Reset) */
		public NewLayout line(int tabNo) {
			lines.add(tabNo);
			return this;
		}

		/** true = the fields and buttons of the tab stand in one line */
		public boolean isLine(int tabNo) {
			return lines.contains(tabNo);
		}

		/** the table of tab tabNo in a box that is closed at the start; its closed title shows the number of rows ("2 meters") */
		public NewLayout table(int tabNo, String title, String one, String many) {
			tables.put(tabNo, new LayoutGroup(tabNo, title, true, new String[] { one, many }, true));
			return this;
		}

		/** titles of the boxes the layout does not name, by tab (normal windows; a testing page has its own tab titles) */
		/** the compact look approved by Sir 1 Jan 2027 (normal window only, see COMPACT_CSS) */
		public NewLayout compact() {
			compact = true;
			return this;
		}

		public boolean isCompact() {
			return compact;
		}

		public NewLayout titles(String... tabTitles) {
			titles = tabTitles == null ? new String[0] : tabTitles.clone();
			return this;
		}

		/** title of tab tabNo given by titles(), null = none */
		public String title(int tabNo) {
			return tabNo >= 0 && tabNo < titles.length ? titles[tabNo] : null;
		}

		/** true = the layout has a box that opens / closes (then the "show / hide all boxes" icon is useful) */
		public boolean hasCollapsible() {
			for (LayoutGroup g : groups) {
				if (g.collapsible)
					return true;
			}
			for (LayoutGroup g : tables.values()) {
				if (g.collapsible)
					return true;
			}
			return false;
		}

		/** the table of tab tabNo in a box that is always open (the main list of a queue window) */
		public NewLayout openTable(int tabNo, String title) {
			tables.put(tabNo, new LayoutGroup(tabNo, title, false, null, true));
			return this;
		}

		/** the buttons of tab tabNo stay at the bottom of the screen while the user scrolls through the box */
		public NewLayout bar(int tabNo) {
			bars.add(tabNo);
			return this;
		}

		public int getColumns() {
			return columns;
		}

		/** boxes of fields of a tab, empty = the tab keeps the normal layout */
		public List<LayoutGroup> groups(int tabNo) {
			List<LayoutGroup> list = new ArrayList<>();
			for (LayoutGroup g : groups) {
				if (g.tabNo == tabNo)
					list.add(g);
			}
			return list;
		}

		public boolean isWide(String columnName) {
			return columnName != null && wide.contains(columnName.toUpperCase());
		}

		/** true = the field of this column is not shown on this page in any tab (it stays in the hidden normal form, still loaded) */
		public boolean isHidden(String columnName) {
			return columnName != null && hidden.contains(columnName.toUpperCase());
		}

		/** box of the table of a tab, null = none */
		public LayoutGroup tableGroup(int tabNo) {
			return tables.get(tabNo);
		}

		/** box of the table of a tab; a table the layout does not name: an open box titled with the tab title */
		public LayoutGroup tableGroup(int tabNo, String title) {
			LayoutGroup g = tables.get(tabNo);
			return g != null ? g : autoTables.computeIfAbsent(tabNo, n -> new LayoutGroup(n, title == null ? "" : title, false, null, true));
		}

		/** one open box with all fields of a form tab the layout does not name (same box object every time: see groupBox) */
		public LayoutGroup autoGroup(int tabNo, String title) {
			return autoGroups.computeIfAbsent(tabNo, n -> new LayoutGroup(n, title == null ? "" : title, false, null, false));
		}

		public boolean isBar(int tabNo) {
			return bars.contains(tabNo);
		}
	}

	/** a box of the new layout on the page: title line (click = open / close) and body (the fields or the table) */
	public static final class GroupBox {
		final LayoutGroup spec;
		final GridTab tab;
		final Div root = new Div();
		final Div head = new Div();
		final Div body = new Div();
		final Label peekLabel;
		LayoutHost host;
		boolean open;

		GroupBox(GridTab tab, LayoutGroup spec) {
			this.tab = tab;
			this.spec = spec;
			root.setSclass("lesco-nl-grp");
			head.setSclass("lesco-nl-ghead");
			Label title = new Label(spec.title);
			title.setSclass("lesco-nl-gtitle");
			head.appendChild(title);
			if (spec.collapsible) {
				peekLabel = new Label("");
				peekLabel.setSclass("lesco-nl-peek");
				head.appendChild(peekLabel);
				Label hint = new Label("click to open / close");
				hint.setSclass("lesco-nl-hint");
				head.appendChild(hint);
				LayoutUtils.addSclass("lesco-nl-click", head);
				head.addEventListener(Events.ON_CLICK, e -> {
					setOpen(!open);
					if (host != null)
						host.sync();
				});
				setOpen(spec.startOpen);
			} else {
				peekLabel = null;
				open = true;
			}
			body.setSclass("lesco-nl-gbody");
			root.appendChild(head);
			root.appendChild(body);
		}

		/** the box on the page */
		public Div root() {
			return root;
		}

		/** the place of the fields / the table */
		public Div body() {
			return body;
		}

		void setOpen(boolean o) {
			open = o;
			if (o)
				LayoutUtils.removeSclass("lesco-nl-closed", root);
			else
				LayoutUtils.addSclass("lesco-nl-closed", root);
		}

		/** title of the closed box: the values named in the layout, or the number of rows of the table */
		void refreshPeek() {
			if (peekLabel == null || spec.peek == null)
				return;
			String text = "";
			if (spec.table) {
				int n = tab != null && tab.isOpen() ? tab.getRowCount() : 0;
				text = n == 1 ? "1 " + spec.peek[0] : n + " " + spec.peek[1];
			} else if (tab != null && tab.getRowCount() > 0) {
				StringBuilder sb = new StringBuilder();
				for (int i = 0; i + 1 < spec.peek.length; i += 2) {
					Object v = tab.getValue(spec.peek[i + 1]);
					String value = v instanceof java.sql.Timestamp
							? org.compiere.util.DisplayType.getDateFormat(org.compiere.util.DisplayType.Date).format(v)
							: v == null ? "" : v.toString().trim();
					if (value.isEmpty())
						continue;
					if (sb.length() > 0)
						sb.append("  \u00B7  ");
					sb.append(spec.peek[i].isEmpty() ? value : spec.peek[i] + " " + value);
				}
				text = sb.toString();
			}
			if (!text.equals(peekLabel.getValue()))
				peekLabel.setValue(text);
		}
	}

	/**
	 * new layout of the box that shows this tab (testing page), or of the normal window (e.g. Customer Services Panel from the menu, see
	 * {@link #realLayout}); null = the tab keeps the normal layout
	 */
	public static NewLayout newLayout(GridTab tab) {
		if (tab == null)
			return null;
		EmbeddedWindow window = embedded(tab.getWindowNo());
		if (window != null) {
			if (window.section == null || window.page == null)
				return null;
			return window.page.layouts.get(tab.getAD_Window_ID());
		}
		return realLayout(tab.getAD_Window_ID());
	}

	// ----- the new layout in the normal window (user 1 Jan 2027, after all CS testing boxes were OK: "also do it on Customer Services
	// Panel window"). Same layout as box 1 of the CS Testing Window; own switch, so the window and the testing page can be turned off apart.

	/** AD_SysConfig switch of the new layout in the normal Customer Services Panel window: N = the old look (no row = Y) */
	private static final String REAL_WINDOW_SWITCH = "LESCO_UI_CS_PANEL_NEW_LAYOUT";

	/** new layouts of normal windows, by AD_Window_ID */
	private static final Map<Integer, NewLayout> REAL_LAYOUTS = new HashMap<>(); // filled below the column lists (static order)

	/** new layout of a normal window (not in a testing page), null = none or switched off */
	public static NewLayout realLayout(int windowId) {
		NewLayout l = REAL_LAYOUTS.get(windowId);
		if (l == null || !org.compiere.model.MSysConfig.getBooleanValue(REAL_WINDOW_SWITCH, true, Env.getAD_Client_ID(Env.getCtx())))
			return null;
		return l;
	}

	/** customer detail columns (same in every CS window; CP-52 uses other names for 4 of them, a missing column is skipped) */
	private static final String[] CUSTOMER_COLUMNS = { "CUSTOMER_NO", "CUSTOMERID", "REF_NO", "ReferenceNo", "Name", "PRESENT_OCCUPANT",
			"PRESENTOCCUPANT", "OLD_REF_NO", "ADDRESS", "NIC", "OCCUPANT_CNIC", "NTN", "GST", "GOVT_DEPARTMENT" };
	private static final String[] CONNECTION_COLUMNS = { "CONNECTION_DATE", "CONNECTIONDATE", "TARIFF", "LOAD", "Classification",
			"RURAL_URBAN", "SEASON_STATUS", "NO_OF_MTR_SET", "NO_OF_ACS", "NO_OF_TVS", "SECURITY_AMOUNT", "BANK_GURANTEE", "ELECTRICITY_DUTY",
			"IT_EXEMPTION" };
	private static final String[] BILLING_COLUMNS = { "BILLING_MONTH", "READING_DATE", "UNIT_BILLED", "BILL_AMOUNT", "DUE_DATE",
			"LAST_BILL_PAID", "AREAS_AGE", "UNPAID_DEBT", "DISPUTED_AMNT", "DETECTION_BILL", "INSTALMENT" };

	static {
		// Customer Services Panel (1000376): tabs 0 Find Customer (one line), 1 Customer Detail (3 boxes), 2 Meters (table, closed),
		// 3 Transactions (buttons at the bottom of the screen)
		// (Sir, 1 Jan 2027: the Customer box is open at the start but the show / hide all icon closes it too: customerCloses = true)
		REAL_LAYOUTS.put(1000376, customerBoxes(new NewLayout(1000376), 1, true).line(0).table(2, "Meters", "meter", "meters").bar(3)
				.compact()); // Sir 1 Jan 2027: compact look (COMPACT_DEMO.html), this window first
		// user 1 Jan 2027, after the panel was OK: "now also do for all windows of customer services panel" = the windows its buttons,
		// the queue and the finalized list open; same layout as their boxes in the CS Testing Window (box titles = the tab titles used there)
		realTransaction(1000127, 2, "Due Date Extension History", new String[] { "Date", "TRANSACTION_DATE", "Month", "BILL_MONTH" }, 5,
				"Customer Detail", "Meter Detail", "Due Date Extension History", "Due Date Extension", "User", "Actions");
		realTransaction(1000409, 3, "Instalment History", new String[] { "Date", "TRANSACTION_DATE", "Balance", "BALANCE_AMOUNT" }, 6,
				"Customer Detail", "Meter Detail", "Heading", "Instalment History", "Bill Instalment", "User", "Actions");
		realTransaction(1000414, 3, "Instalment History", new String[] { "Date", "TRANSACTION_DATE", "Balance", "BALANCE_AMOUNT" }, 5,
				"Customer Detail", "Meter Detail", "Heading", "Instalment History", "Withdraw Instalment", "Actions");
		realTransaction(1000385, 3, "PTV Fee Adjustment History", new String[] { "Date", "TRANSACTION_DATE", "Amount", "Amount" }, 6,
				"Customer Detail", "Meter Detail", "Heading", "PTV Fee Adjustment History", "PTV Fee Adjustment", "User", "Actions");
		realTransaction(1000422, 2, "WAPDA Employee Detail", new String[] { "EPF No.", "EPF_NO", "", "Name" }, 4,
				"Customer Detail", "Meter Detail", "WAPDA Employee Detail", "WE Free Supply", "Actions");
		realTransaction(1000403, 3, "Withdraw LPS History", new String[] { "Date", "TRANSACTION_DATE", "LPS", "LPS" }, 5,
				"Customer Detail", "Meter Detail", "Heading", "Withdraw LPS History", "Withdraw LPS", "Actions");
		realTransaction(1001173, -1, null, null, 3, "Customer Detail", "Meter Detail", "MDI Detail", "Actions");
		realTransaction(1001175, -1, null, null, 3, "Customer Detail", "Meter Detail", "MDI Detail", "Actions"); // Change MDI History (view)
		realCp52(1000731); // CP-52
		realCp52(1000743); // CP-52 (view)
		realQueue(1000393, "Transactions", "Filter", "Transactions", "Actions"); // Customer Services Queue
		realQueue(1000420, "Finalized Transactions", "Filter", "Finalized Transactions", "Actions"); // Finalized CS Transactions
		realQueue(1000885, "Documents", "Filter", "Documents", "Actions"); // Domestic Relief Control Panel
	}

	/**
	 * a transaction window (Due Date Extension, Bill Installment, ...): customer boxes (tab 0), Meter Detail closed (tab 1), the history
	 * closed (its date in the title), the transaction itself one open box, Submit at the bottom of the screen
	 */
	private static void realTransaction(int windowId, int historyTab, String historyTitle, String[] historyPeek, int buttonTab,
			String... tabTitles) {
		NewLayout l = customerBoxes(new NewLayout(windowId), 0).titles(tabTitles)
				.group(1, "Meter Detail", true, new String[] { "Meter", "METERNUMBER", "", "METER_STATUS" });
		if (historyTab >= 0)
			l.group(historyTab, historyTitle, true, historyPeek);
		REAL_LAYOUTS.put(windowId, l.bar(buttonTab).line(buttonTab));
	}

	/** CP-52 and CP-52 (view): same 10 tabs */
	private static void realCp52(int windowId) {
		REAL_LAYOUTS.put(windowId, customerBoxes(new NewLayout(windowId), 0)
				.titles("Customer Details", "Meters Information", "Consumption History", "Adjustment Category", "For WAPDA Employee",
						"Current Meter Info", "Total Units", "Subsidies Adjustments", "Pre-approval", "Actions")
				.group(1, "Meters Information", true, new String[] { "Meter", "METERNUMBER", "", "MeterStatus" })
				.group(2, "Consumption History", true, new String[] { "Month", "MONTH", "Units", "UNITS" })
				.group(4, "For WAPDA Employee", true, new String[] { "Total Amount", "TOTAL_AMOUNT" })
				.bar(9));
	}

	/** a queue window: filter in one line, the list in an open box, the buttons at the bottom of the screen */
	private static void realQueue(int windowId, String listTitle, String... tabTitles) {
		REAL_LAYOUTS.put(windowId, new NewLayout(windowId).titles(tabTitles).line(0).openTable(1, listTitle).bar(2));
	}

	/**
	 * the customer detail of tab tabNo in 3 boxes (design approved by Sir): Customer always open; Connection and Tariff / Billing closed with
	 * their key values in the title; 6 fields per row, Name and Address double width; the record ID and the heading line of a history hidden
	 */
	protected static NewLayout customerBoxes(NewLayout l, int tabNo) {
		return customerBoxes(l, tabNo, false);
	}

	/**
	 * @param customerCloses true = the Customer box is open at the start but closes too (title click / "show / hide all boxes" icon), its
	 *            closed title shows Customer ID and Name (Sir, 1 Jan 2027; first in the Customer Services Panel window)
	 */
	protected static NewLayout customerBoxes(NewLayout l, int tabNo, boolean customerCloses) {
		l.columns(6);
		if (customerCloses)
			l.openGroup(tabNo, "Customer", new String[] { "Customer ID", "CUSTOMER_NO", "", "Name" }, CUSTOMER_COLUMNS);
		else
			l.group(tabNo, "Customer", false, null, CUSTOMER_COLUMNS);
		return l
				.group(tabNo, "Connection and Tariff", true, new String[] { "Tariff", "TARIFF", "Load", "LOAD", "", "Classification" },
						CONNECTION_COLUMNS)
				.group(tabNo, "Billing", true, new String[] { "Bill", "BILL_AMOUNT", "Due", "DUE_DATE", "Unpaid", "UNPAID_DEBT" },
						BILLING_COLUMNS)
				.wide("Name", "ADDRESS")
				.hide("CS_PANELFILTER_ID", "HEADINGFIELD");
	}

	/** host of the boxes of a window: its testing-page box, or the normal window (made when asked with create) */
	private static LayoutHost host(int windowNo, boolean create) {
		EmbeddedWindow embedded = embedded(windowNo);
		if (embedded != null)
			return embedded.section == null ? null : embedded.section.host;
		ADWindow window = windowNo > 0 && SessionManager.getAppDesktop() != null ? ADWindow.get(windowNo) : null;
		if (window == null || window.getADWindowContent() == null)
			return null;
		Component c = window.getADWindowContent().getComponent();
		if (c == null)
			return null;
		LayoutHost host = (LayoutHost) c.getAttribute(REAL_HOST_ATTR);
		if (host == null && create) {
			host = new LayoutHost();
			host.allButton = window.getADWindowContent().getToolbar().getLescoAllBoxesButton();
			c.setAttribute(REAL_HOST_ATTR, host);
		}
		return host;
	}

	private static final String REAL_HOST_ATTR = "lesco.newlayout.host";

	/** toolbar icon "show / hide all boxes" of a normal window with the new layout (ADWindowToolbar) */
	public static void toggleAllBoxes(int windowNo) {
		LayoutHost host = host(windowNo, false);
		if (host != null)
			host.toggleAll();
	}

	/** true = the toolbar of this normal window shows the "show / hide all boxes" icon (Consolidated View with the new layout) */
	public static boolean showAllBoxesButton(int windowNo, int windowId) {
		NewLayout l = embedded(windowNo) == null ? realLayout(windowId) : null;
		return l != null && l.hasCollapsible(); // a queue window has no box that closes: no icon
	}

	/**
	 * a tab of a normal window with the new layout is built (ADTabpanel): the window gets the class lesco-nlw and the grid the CSS of the new
	 * layout for normal windows (the testing page has its own CSS)
	 * @return the CSS to add to the tab, null = none (testing page)
	 */
	public static org.zkoss.zul.Style realWindowStyle(GridTab tab) {
		if (tab == null || embedded(tab.getWindowNo()) != null)
			return null;
		ADWindow window = ADWindow.get(tab.getWindowNo());
		if (window != null && window.getADWindowContent() != null && window.getADWindowContent().getComponent() != null)
		{
			HtmlBasedComponent w = window.getADWindowContent().getComponent();
			LayoutUtils.addSclass("lesco-nlw", w);
			// compact look (Sir 1 Jan 2027) when the window's layout asks for it and its switch is not N
			NewLayout l = realLayout(tab.getAD_Window_ID());
			if (l != null && l.isCompact()
					&& org.compiere.model.MSysConfig.getBooleanValue(COMPACT_SWITCH, true, Env.getAD_Client_ID(Env.getCtx())))
				LayoutUtils.addSclass("lesco-nlw-compact", w);
			else
				LayoutUtils.removeSclass("lesco-nlw-compact", w);
		}
		org.zkoss.zul.Style style = new org.zkoss.zul.Style();
		style.setContent(REAL_CSS);
		return style;
	}

	/** title of a box without a name: the testing page's tab title, else the tab name */
	public static String layoutTitle(GridTab tab) {
		String t = tabTitle(tab);
		if (t == null && tab != null) {
			NewLayout l = newLayout(tab);
			t = l == null ? null : l.title(tab.getTabNo());
		}
		return t != null ? t : tab == null ? "" : tab.getName();
	}

	/** makes a box of the new layout for a tab (ADTabpanel: fields, DetailPane: table) and registers it with its page box / window */
	public static GroupBox groupBox(GridTab tab, LayoutGroup spec) {
		GroupBox box = new GroupBox(tab, spec);
		// compact look: the "click to open / close" text is hidden, the title says it on mouse-over instead
		NewLayout layout = newLayout(tab);
		if (spec.collapsible && layout != null && layout.isCompact())
			box.head.setTooltiptext("click to open / close");
		LayoutHost host = host(tab.getWindowNo(), true);
		if (host != null) {
			box.host = host;
			// a box built again (the tab's view was built again) replaces its old one; boxes not yet on the page are kept
			host.groups.removeIf(g -> g.tab == tab && g.spec == spec);
			host.groups.add(box);
			host.sync();
		}
		box.refreshPeek();
		return box;
	}

	/** the titles of the closed boxes of the window show its values now (called when its data changed); never throws */
	public static void refreshPeeks(int windowNo) {
		try {
			LayoutHost host = host(windowNo, false);
			if (host == null || host.groups.isEmpty())
				return;
			for (GroupBox g : host.groups)
				g.refreshPeek();
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "New layout: box titles not refreshed", e);
		}
	}

	/** title of a tab in a testing page, null = the tab is in a normal window */
	public static String tabTitle(GridTab tab) {
		EmbeddedWindow window = tab == null ? null : embedded(tab.getWindowNo());
		if (window == null || window.section == null)
			return null;
		int i = tab.getTabNo();
		return i >= 0 && i < window.section.tabTitles.length ? window.section.tabTitles[i] : tab.getName();
	}

	/** line over a table that shows rows only for some documents (the tab has a display logic), null = no line */
	public static String tabNote(GridTab tab) {
		return tabTitle(tab) == null || Util.isEmpty(tab.getDisplayLogic(), true) ? null
				: "Always shown. It has rows only when the document is of this type.";
	}

	/** max height of a table in a testing page, 0 = the tab is in a normal window */
	public static int tableMaxHeight(GridTab tab) {
		return tab != null && embedded(tab.getWindowNo()) != null ? TABLE_MAX_HEIGHT : 0;
	}

	/** false only for a window in a testing page that is hidden or whose box is not the active one (it must not react to keys) */
	public static boolean isKeyTarget(int windowNo) {
		EmbeddedWindow window = embedded(windowNo);
		return window == null || (window.page.active == window.section && LayoutUtils.isReallyVisible(window.page));
	}

	/** window number of the tab in the desktop: the one of the page for a window in a testing page, else windowNo itself */
	public static int tabWindowNo(int windowNo) {
		EmbeddedWindow window = embedded(windowNo);
		return window == null ? windowNo : window.page.getWindowNo();
	}

	@Override
	public void onPageAttached(Page newpage, Page oldpage) {
		super.onPageAttached(newpage, oldpage);
		for (Component c = getParent(); c != null; c = c.getParent()) {
			if (c instanceof Tabpanel) {
				((Tabpanel) c).setOnCloseHandler(new CloseHandler());
				break;
			}
		}
	}

	/** closing the page: every box with unsaved changes asks first, as its window does */
	private class CloseHandler implements ITabOnCloseHandler {
		@Override
		public void onClose(Tabpanel tabPanel) {
			ask(0, tabPanel);
		}

		private void ask(int index, Tabpanel tabPanel) {
			for (int i = index; i < sections.size(); i++) {
				Section s = sections.get(i);
				if (s.window != null && s.window.getADWindowContent().isPendingChanges()) {
					final int next = i + 1;
					goTo(s);
					s.window.getADWindowContent().onExit(ok -> {
						if (Boolean.TRUE.equals(ok))
							ask(next, tabPanel);
					});
					return;
				}
			}
			timer.stop();
			PAGES.remove(LescoTestingPage.this);
			tabPanel.getLinkedTab().close();
			IDesktop desktop = SessionManager.getAppDesktop();
			for (Section s : sections) {
				if (s.window != null)
					desktop.unregisterWindow(s.window.getADWindowContent().getWindowNo());
			}
			desktop.unregisterWindow(getWindowNo());
		}
	}
}
