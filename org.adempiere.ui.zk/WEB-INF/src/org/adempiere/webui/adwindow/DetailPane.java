/***********************************************************************
 * This file is part of iDempiere ERP Open Source                      *
 * http://www.idempiere.org                                            *
 *                                                                     *
 * Copyright (C) Contributors                                          *
 *                                                                     *
 * This program is free software; you can redistribute it and/or       *
 * modify it under the terms of the GNU General Public License         *
 * as published by the Free Software Foundation; either version 2      *
 * of the License, or (at your option) any later version.              *
 *                                                                     *
 * This program is distributed in the hope that it will be useful,     *
 * but WITHOUT ANY WARRANTY; without even the implied warranty of      *
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the        *
 * GNU General Public License for more details.                        *
 *                                                                     *
 * You should have received a copy of the GNU General Public License   *
 * along with this program; if not, write to the Free Software         *
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,          *
 * MA 02110-1301, USA.                                                 *
 *                                                                     *
 * Contributors:                                                       *
 * - hengsin                         								   *
 **********************************************************************/
package org.adempiere.webui.adwindow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.adempiere.base.IServiceHolder;
import org.adempiere.util.GridRowCtx;
import org.adempiere.webui.ClientInfo;
import org.adempiere.webui.LayoutUtils;
import org.adempiere.webui.action.Actions;
import org.adempiere.webui.action.IAction;
import org.adempiere.webui.component.ADTabListModel.ADTabLabel;
import org.adempiere.webui.component.Label;
import org.adempiere.webui.component.Panel;
import org.adempiere.webui.component.Tab;
import org.adempiere.webui.component.Tabbox;
import org.adempiere.webui.component.ToolBar;
import org.adempiere.webui.component.ToolBarButton;
import org.adempiere.webui.component.Window;
import org.adempiere.webui.session.SessionManager;
import org.adempiere.webui.theme.ThemeManager;
import org.adempiere.webui.util.Icon;
import org.adempiere.webui.util.ZKUpdateUtil;
import org.adempiere.webui.window.CustomizeGridViewDialog;
import org.adempiere.webui.window.WRecordInfo;
import org.compiere.model.DataStatusEvent;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.model.MSysConfig;
import org.compiere.model.MToolBarButton;
import org.compiere.util.Env;
import org.compiere.util.Msg;
import org.compiere.util.Util;
import org.zkoss.image.AImage;
import org.zkoss.zhtml.Br;
import org.zkoss.zhtml.Style;
import org.zkoss.zhtml.Table;
import org.zkoss.zhtml.Td;
import org.zkoss.zhtml.Tr;
import org.zkoss.zhtml.Text;
import org.zkoss.zk.au.out.AuScript;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.Execution;
import org.zkoss.zk.ui.Executions;
import org.zkoss.zk.ui.HtmlBasedComponent;
import org.zkoss.zk.ui.IdSpace;
import org.zkoss.zk.ui.Page;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.EventListener;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.event.KeyEvent;
import org.zkoss.zk.ui.sys.ExecutionCtrl;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.A;
import org.zkoss.zul.Div;
import org.adempiere.webui.component.FlexHlayout;
import org.zkoss.zul.Hlayout;
import org.zkoss.zul.LayoutRegion;
import org.zkoss.zul.Popup;
import org.zkoss.zul.Separator;
import org.zkoss.zul.Space;
import org.zkoss.zul.Tabpanels;
import org.zkoss.zul.Tabs;
import org.zkoss.zul.Toolbar;

/**
 * Detail panel that display the child tabs of a parent {@link ADTabpanel} tab.<br/>
 * Implemented as a panel with {@link Tabbox}.
 *
 * @author hengsin
 */
public class DetailPane extends Panel implements EventListener<Event>, IdSpace {
	/**
	 * generated serial id
	 */
	private static final long serialVersionUID = 3764215603459946930L;

	public static final String BTN_PROCESS_ID = "BtnProcess";

	public static final String BTN_DELETE_ID = "BtnDelete";

	public static final String BTN_EDIT_ID = "BtnEdit";

	public static final String BTN_NEW_ID = "BtnNew";

	public static final String BTN_SAVE_ID = "BtnSave";

	public static final String BTN_QUICK_FORM_ID = "BtnQuickForm";

	public static final String BTN_CUSTOMIZE_ID = "BtnCustomize";

	private static final String BTN_TOGGLE_ID = "BtnToggle";

	/** Boolean execution attribute to indicate tabbox is handling ON_SELECT event **/
	private static final String TABBOX_ONSELECT_ATTRIBUTE = "detailpane.tabbox.onselect";

	/** event after handling of ON_SElECT event of a detail tab */
	private static final String ON_POST_SELECT_TAB_EVENT = "onPostSelectTab";

	/** Attribute use by {@link #messageContainers} to hold status text **/
	private static final String STATUS_TEXT_ATTRIBUTE = "status.text";

	/** Attribute use by {@link #messageContainers} to hold error text **/
	private static final String STATUS_ERROR_ATTRIBUTE = "status.error";

	private static final String CUSTOMIZE_IMAGE = "images/Customize16.png";
	private static final String DELETE_IMAGE = "images/Delete16.png";
	private static final String EDIT_IMAGE = "images/EditRecord16.png";
	private static final String NEW_IMAGE = "images/New16.png";
	private static final String PROCESS_IMAGE = "images/Process16.png";
	private static final String SAVE_IMAGE = "images/Save16.png";
	private static final String QUICK_FORM_IMAGE = "images/QuickForm16.png";
	private static final String TOGGLE_IMAGE = "images/Multi16.png";

	/** tabbox for AD_Tabs **/
	private Tabbox tabbox;

	/** Registered event listener for DetailPane events **/
	private EventListener<Event> eventListener;

	/** AD_Tab_ID:FlexHlayout. Message (status, error) container for each tab. **/
	private Map<Integer, FlexHlayout> messageContainers = new HashMap<Integer, FlexHlayout>();

	/** content for message popup **/
	private Div msgPopupCnt;

	/** message popup window **/
	private Window msgPopup;

	/** last selected tab index **/
	private int prevSelectedIndex = 0;

	/** Vlayout used when consolidated view is active **/
	private org.zkoss.zul.Vlayout consolidatedLayout;

	/**
	 * On activate event for detail tab.<br/>
	 * Use to activate detail tab or notify detail tab after header tab change.
	 */
	public static final String ON_ACTIVATE_DETAIL_EVENT = "onActivateDetail";

	/** on delete event for selected tab **/
	public static final String ON_DELETE_EVENT = "onDelete";

	/** on new event for selected tab **/
	public static final String ON_NEW_EVENT = "onNew";

	/** event to edit current row of selected tab **/
	public static final String ON_EDIT_EVENT = "onEdit";

	/** on save event for selected tab **/
	public static final String ON_SAVE_EVENT = "onSave";

	/** on quick form event for selected tab **/
	public static final String ON_QUICK_FORM_EVENT = "onQuickForm";

	/**
	 * Record navigation event for selected tab.<br/>
	 * Event data is the navigation action (previous, next, first and last).
	 */
	public static final String ON_RECORD_NAVIGATE_EVENT = "onRecordNavigate";

	/**
	 * default constructor
	 */
	public DetailPane() {
		tabbox = new Tabbox();
		tabbox.setParent(this);
		tabbox.addEventListener(Events.ON_SELECT, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				fireActivateDetailEvent();
				Events.postEvent(new Event(ON_POST_SELECT_TAB_EVENT, DetailPane.this));
				Executions.getCurrent().setAttribute(TABBOX_ONSELECT_ATTRIBUTE, Boolean.TRUE);
			}
		});
		tabbox.setSclass("adwindow-detailpane-tabbox");
		tabbox.setTabscroll(true);
		ZKUpdateUtil.setWidth(tabbox, "100%");

		createPopup();

		this.setSclass("adwindow-detailpane");

		addEventListener(LayoutUtils.ON_REDRAW_EVENT, this);

		setId("detailPane");

	}

	/** 2026-07-06
	 * Ahmad Raza: Master entry/exit for the custom Consolidated View.
	 * <p>
	 * <b>Entering (consolidated = true):</b><br>
	 * Creates a ZK {@code Vlayout} (consolidatedLayout) and re-parents every child-tab's
	 * content into it, stacking them vertically so the user can scroll through all data
	 * in one continuous page without switching tabs:
	 * <ul>
	 *   <li>The header tab's form content div is moved to the top of the Vlayout and its
	 *       fields are rebuilt into a compact 3-column CSS grid by
	 *       {@link ADTabpanel#enterConsolidated3ColLayout()}.</li>
	 *   <li>Single Row Layout child tabs: only the form content div is moved; the ZK form
	 *       widget stays in place (hidden) so its editor state, event wiring, and IdSpace
	 *       membership are all preserved for restoration on exit.</li>
	 *   <li>Multi Row Layout child tabs: the whole tab panel is re-parented into the Vlayout
	 *       and the ZK GridView is hidden behind a custom plain-HTML table that is built
	 *       asynchronously via a single {@code Events.echoEvent} after the loop, to avoid
	 *       N sequential server round-trips that would cause tables to appear one-by-one.</li>
	 *   <li>All child tabs are set read-only; the original tabbox is hidden (not destroyed).</li>
	 * </ul>
	 * <b>Exiting (consolidated = false):</b><br>
	 * Reverses every step above exactly — components are moved back to their original parents,
	 * styles/vflex/heights are restored, the tabbox is made visible again, and
	 * consolidatedLayout is discarded. No ZK widget is ever re-created.
	 * </p>
	 * @param consolidated   true to activate Consolidated View, false to return to Tab View
	 * @param headerTabParam the header (top-level) ADTabpanel that owns this DetailPane
	 */
	public void setConsolidatedMode(boolean consolidated, IADTabpanel headerTabParam) {
		if (consolidated) {
			if (consolidatedLayout != null) {
				// Already in consolidated mode — nothing to rebuild
				return;
			}
			int tabCount = getTabcount();

			consolidatedLayout = new org.zkoss.zul.Vlayout();
			lescoFillGridTab = null; // LESCO UI 13: set again below if a table section fills the window height
			ZKUpdateUtil.setHflex(consolidatedLayout, "1");
			ZKUpdateUtil.setVflex(consolidatedLayout, "1");
			consolidatedLayout.setSpacing("0");
			consolidatedLayout.setStyle(
					"overflow: auto; padding: 0; box-sizing: border-box; "
							+ "border: 1px solid #c8c8c8; border-radius: 3px; "
							+ "background: #fff; margin: 0 16px 16px 16px;");
			// LESCO UI 8: LESCO look windows -> sections can stand side by side (Section Width, CSS in ADTabpanel)
			if (headerTabParam != null && headerTabParam.getGridTab() != null
					&& ADTabpanel.isLescoUIWindow(headerTabParam.getGridTab().getAD_Window_ID()))
				consolidatedLayout.setSclass("lesco-cv-layout");

			if (headerTabParam instanceof ADTabpanel) {
				ADTabpanel headerADTab = (ADTabpanel) headerTabParam;
				// Append consolidatedLayout as sibling of formContainer inside the ADTabpanel,
				// then hide formContainer.  The Borderlayout itself is hidden (not destroyed),
				// so its server-side state is intact for restoration.
				((org.zkoss.zk.ui.Component) headerTabParam).appendChild(consolidatedLayout);
				headerADTab.setFormContainerVisible(false);

				// Header tab form content as the first section
				org.zkoss.zk.ui.Component headerFormDiv = headerADTab.getFormContentDiv();
				if (headerFormDiv != null) {
					headerFormDiv.setAttribute("consolidated.header.div", Boolean.TRUE);
					// Clear vflex so the div auto-sizes to content inside the Vlayout
					if (headerFormDiv instanceof org.zkoss.zk.ui.HtmlBasedComponent)
						((org.zkoss.zk.ui.HtmlBasedComponent) headerFormDiv).setVflex(null);
					headerFormDiv.detach();
					consolidatedLayout.appendChild(headerFormDiv);
					if (headerADTab.getGridTab().isSingleRow())
						headerADTab.enterConsolidated3ColLayout();
					headerADTab.setConsolidatedReadOnly(true);
				}
			} else {
				// Fallback: attach inside DetailPane (no header section)
				appendChild(consolidatedLayout);
			}

			// 2026-07-06
			// Ahmad Raza: Collect all Multi Row tab builds and fire them in a single echo event.
			// Firing one Events.echoEvent per tab (the original approach) produced N sequential
			// server round-trips, causing each custom table to appear one-by-one with a visible
			// delay. Batching them here means the client receives all tables in one AU response.
			final List<Object[]> pendingMultiRowBuilds = new ArrayList<>();

			for (int i = 0; i < tabCount; i++) {
				IADTabpanel tabPanel = getADTabpanel(i);
				if (tabPanel == null) continue;

				// LESCO: isConsolidatedFormTab = Single Row tab, unless its table is listed in LESCO_CV_GRID_TABLES
				if (isConsolidatedFormTab(tabPanel.getGridTab()) && tabPanel instanceof ADTabpanel) {
					// Form (single-row) view: extract just the form content Vlayout so it
					// flows naturally in the Vlayout without a Borderlayout inner scroll.
					ADTabpanel adTab = (ADTabpanel) tabPanel;
					// Build the field editors and refresh their display-logic state up front,
					// rather than relying on tabPanel.activate(true) below: that only posts
					// ON_ACTIVATE_EVENT, processed after this method returns, so on a tab's
					// very first activation enterConsolidated3ColLayout() would otherwise run
					// against an empty/stale editors list and render no fields at all.
					tabPanel.createUI();
					tabPanel.dynamicDisplay(0);
					org.zkoss.zk.ui.Component formDiv = adTab.getFormContentDiv();
					if (formDiv != null) {
						// The adtab-form Vlayout also contains listPanel (GridView with
						// id="gridView").  Moving it into the header ADTabpanel's IdSpace
						// would create a duplicate "gridView" ID.  Detach it first and
						// store the reference on formDiv so we can restore it later.
						org.zkoss.zk.ui.Component listPanel = adTab.getGridView();
						if (listPanel != null && listPanel.getParent() == formDiv) {
							listPanel.detach(); // temporarily unparented during consolidated mode
							formDiv.setAttribute("consolidated.form.div.listpanel", listPanel);
						}
						formDiv.setAttribute("consolidated.form.div", i);
						if (formDiv instanceof org.zkoss.zk.ui.HtmlBasedComponent)
							((org.zkoss.zk.ui.HtmlBasedComponent) formDiv).setVflex(null);
						formDiv.detach();
						consolidatedLayout.appendChild(formDiv);
						adTab.enterConsolidated3ColLayout();
					}
					adTab.setConsolidatedReadOnly(true);
					tabPanel.activate(true);
				} else {
					// Grid (multi-row) view: append whole panel sized to the record count.
					// Up to 15 records, let the browser size the grid to its natural content
					// height (no scroll). Beyond that, cap at a fixed 250px and let the grid
					// scroll internally, same as before.
					if (tabPanel instanceof ADTabpanel && !tabPanel.isGridView()) {
						((ADTabpanel) tabPanel).switchRowPresentation();
						// LESCO: a Single Row tab listed in LESCO_CV_GRID_TABLES returns to its form view on exit
						if (tabPanel.getGridTab().isSingleRow())
							((org.zkoss.zk.ui.Component) tabPanel).setAttribute(CONSOLIDATED_FORCED_GRID, Boolean.TRUE);
					}
					((org.zkoss.zk.ui.Component) tabPanel).setAttribute("consolidated.tab.index", i);
					((org.zkoss.zk.ui.Component) tabPanel).detach();
					((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setVisible(true);

					// Activate (and thus load/bind the GridTab's data into the listbox model)
					// up front, rather than relying on the activate(true) call further below:
					// that one is mostly a no-op re-affirmation -- on a tab's very first switch
					// into Consolidated View, deferring activation meant the row count/model
					// used by the height decision and ROD's initial render batch below was
					// taken against a not-yet-fully-bound listbox, which only settled into a
					// correct state after a second activation (e.g. toggling views back and
					// forth). Activating here ensures the grid is in its steady, fully loaded
					// state before any height/scroll decisions are made.
					tabPanel.activate(true);

					boolean manyRecords = tabPanel.getGridTab().getRowCount() > MULTI_ROW_NATURAL_HEIGHT_LIMIT;
					org.adempiere.webui.adwindow.GridView gridView = tabPanel.getGridView();
					// Table 1 (the real GridView-based grid) is no longer shown -- the custom
					// table below replaces it. All of GridView's own column-sizing/width-cap/
					// restyle/edit-icon setup is now dead weight while it's hidden; commented
					// out rather than deleted so it's easy to bring back GridView's display if
					// the custom table is ever dropped instead.
					/*
					if (gridView != null) {
						// GridView pages its rows when in "detail pane" mode (default page
						// size 10, or a site-configured ZK_PAGING_DETAIL_SIZE) -- that silently
						// truncates the consolidated grid to one page's worth of rows regardless
						// of the height/vflex settings below. Switch off detail paging so every
						// record actually renders; restored on exit.
						gridView.setDetailPaneMode(false, tabPanel.getGridTab());

						// Break multi-word column headers onto one word per line, and size each
						// column to whichever is wider -- its header's longest single word, or
						// its actual sampled data -- so columns stay narrow in this consolidated
						// grid view. Implemented inside GridView itself (where columns are
						// created/owned) rather than mutated externally, so it covers every
						// column consistently. Tab View is unaffected; restored on exit below.
						int totalColumnsWidth = 0;
						if (gridView.getListbox() != null && gridView.getListbox().getColumns() != null) {
							gridView.applyConsolidatedColumnSizing(true);
							totalColumnsWidth = gridView.getTotalColumnsWidth();
						}

						// Cap the grid's own rendered width to the sum of its column widths, so a
						// narrow table (e.g. Name/Active) shrinks to fit with no trailing blank
						// space and no spurious scrollbar, while a wide table (more columns than
						// fit on screen) is unaffected, since its natural content width already
						// exceeds this cap. The Grid widget sets explicit pixel widths on its own
						// internal header/body DOM via client-side JS, which a max-width on the
						// outer wrapper components doesn't reach -- target that inner DOM
						// directly instead, scoped to just this grid's id so Tab View and other
						// tabs are unaffected. CSS max-width always clamps a wider inline width
						// per spec, so this overrides the JS-set width without fighting it.
						if (totalColumnsWidth > 0 && gridView.getListbox() != null) {
							org.zkoss.zul.Grid innerGrid = gridView.getListbox();
							String gridUuid = innerGrid.getUuid();
							Style capWidthStyle = new Style();
							capWidthStyle.setContent(
									"#" + gridUuid + " .z-grid-body, "
									+ "#" + gridUuid + " .z-grid-body table, "
									+ "#" + gridUuid + " .z-grid-header, "
									+ "#" + gridUuid + " .z-grid-header table { "
									+ "max-width: " + totalColumnsWidth + "px !important; }");
							consolidatedLayout.appendChild(capWidthStyle);

							// Restyle to look like a plain bordered table (light-blue bold
							// centered headers, bordered/padded cells, small font) instead of
							// ZK's default grid look -- scoped to this grid's id only.
							Style plainTableLookStyle = new Style();
							plainTableLookStyle.setContent(
									"#" + gridUuid + " .z-grid-header th.z-column { "
									+ "background: #eef3fa !important; border: 1px solid #c8c8c8 !important; "
									+ "padding: 4px 8px !important; font-weight: 600 !important; "
									+ "font-size: 12px !important; text-align: center !important; } "
									+ "#" + gridUuid + " .z-grid-body tr.z-row { height: 24px !important; } "
									+ "#" + gridUuid + " .z-grid-body td.z-row-inner { "
									+ "border: 1px solid #e0e0e0 !important; padding: 3px 8px !important; "
									+ "font-size: 12px !important; }");
							consolidatedLayout.appendChild(plainTableLookStyle);
						}

						// Disable the per-row "edit" pencil indicator in this consolidated grid.
						// Only its icon content is hidden via CSS (not the cell/column itself),
						// so row/column counts stay untouched -- removing the column outright
						// previously broke alignment between headers and data.
						if (gridView.getListbox() != null) {
							org.zkoss.zul.Grid mrGrid = gridView.getListbox();
							String originalGridSclass = mrGrid.getSclass();
							mrGrid.setAttribute("consolidated.grid.original.sclass", originalGridSclass);
							mrGrid.setSclass((originalGridSclass != null ? originalGridSclass + " " : "")
									+ "consolidated-disable-edit-icon");
							Style disableEditIconStyle = new Style();
							disableEditIconStyle.setContent(
									".consolidated-disable-edit-icon .row-indicator, "
									+ ".consolidated-disable-edit-icon .row-indicator-selected { "
									+ "display: none !important; }");
							consolidatedLayout.appendChild(disableEditIconStyle);
						}
					}
					*/
					if (manyRecords) {
						// Fixed height + internal vertical/horizontal scroll. This is the same
						// proven approach already used for tabs over the natural-height limit --
						// reused here at a lower threshold because the natural-height path below
						// is unreliable once ROD (org.zkoss.zul.grid.rod=true in zk.xml) decides
						// not to render every row up front: ROD renders only a batch sized to a
						// guessed viewport, and only loads more on a scroll event, which never
						// fires when the container has no fixed height/scrollbar to begin with.
						// A fixed height keeps a real scrollbar in play, so ROD's on-scroll
						// loading works as designed and all rows become reachable.
						((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setVflex(null);
						((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setHeight(MULTI_ROW_FIXED_HEIGHT);
					} else {
						// Natural height: no fixed height/vflex anywhere along the chain,
						// so each row's actual rendered height determines the total. Only safe
						// for small row counts that fit within ROD's initial render batch.
						((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setVflex(null);
						((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setHeight(null);
						if (gridView != null) {
							gridView.setVflex(null);
							gridView.setHeight(null);
							if (gridView.getListbox() != null) {
								gridView.getListbox().setVflex(null);
								gridView.getListbox().setHeight(null);
							}
						}
					}
					// Table 1 (the real GridView-based grid) is attached but hidden below --
					// kept in the component tree (not skipped entirely) so the existing
					// exit/restore logic that moves it back into its Tabpanel slot on
					// switching back to Tab View keeps working unchanged.
					consolidatedLayout.appendChild((org.zkoss.zk.ui.Component) tabPanel);
					((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setVisible(false);
					// setVisible(false) alone isn't reliable here: on a tab's *second* and
					// later activations, switchRowPresentation() above (called only when
					// !isGridView(), i.e. only the first time a tab switches into grid mode)
					// is skipped, and something inside ADTabpanel's own activation lifecycle
					// (createUI/dynamicDisplay/listPanel rebinding) ends up resetting this
					// component's visible flag back to true afterward -- reproducible by
					// toggling Tab View -> Consolidated -> Tab View -> Consolidated again,
					// which made Table 1 reappear alongside Table 2. A forced CSS
					// display:none survives that regardless of which internal call flips
					// the Java visible flag, since it isn't gated on it.
					org.zkoss.zk.ui.HtmlBasedComponent tabPanelHideComp =
							(org.zkoss.zk.ui.HtmlBasedComponent) tabPanel;
					tabPanelHideComp.setAttribute("consolidated.tabpanel.style.hidden", Boolean.TRUE);
					tabPanelHideComp.setAttribute("consolidated.tabpanel.original.style", tabPanelHideComp.getStyle());
					String tabPanelHideOriginalStyle = tabPanelHideComp.getStyle();
					tabPanelHideComp.setStyle((tabPanelHideOriginalStyle != null ? tabPanelHideOriginalStyle : "")
							+ " display: none !important;");

					final GridTab customTableGridTab = tabPanel.getGridTab();
					Div customTablePlaceholder = new Div();
					// LESCO UI 19: marks the table box for the browser check (lescoCheckTablesInBrowser)
					customTablePlaceholder.setClientAttribute(LESCO_TABLE_BOX_ATTR, "1");
					// UI plan (Sir, 1 Jan 2027): a table of a testing-page box with the new layout stands in its own box that opens /
					// closes (its title is in that box); null = unchanged
					LescoTestingPage.NewLayout lescoNl = LescoTestingPage.newLayout(customTableGridTab);
					LescoTestingPage.LayoutGroup lescoNlTable = lescoNl == null ? null
							: lescoNl.tableGroup(customTableGridTab.getTabNo(), LescoTestingPage.layoutTitle(customTableGridTab));
					// LESCO testing page: title of the tab over the table (drawn by the CSS of the page)
					if (lescoNlTable == null && LescoTestingPage.tabTitle(customTableGridTab) != null)
						customTablePlaceholder.setClientAttribute("data-lesco-title", LescoTestingPage.tabTitle(customTableGridTab));
					if (LescoTestingPage.tabNote(customTableGridTab) != null)
						customTablePlaceholder.setClientAttribute("data-lesco-note", LescoTestingPage.tabNote(customTableGridTab));
					// LESCO_CV_UI_WINDOWS: the table sits in a bordered box like the form sections (new component, dropped on exit)
					if (ADTabpanel.isLescoUIWindow(customTableGridTab.getAD_Window_ID())) {
						customTablePlaceholder.setStyle(ADTabpanel.LESCO_CV_SECTION_STYLE
								+ "padding: 8px 10px; min-height: 80px; overflow-x: auto; "
								// LESCO UI 9 Section Background of the table section (empty = white)
								+ "background: " + ADTabpanel.lescoSectionBackground(customTableGridTab) + ";");
						// LESCO UI 8 Section Width of the table section (side by side)
						String widthSclass = ADTabpanel.lescoSectionWidthSclass(customTableGridTab);
						if (widthSclass != null)
							customTablePlaceholder.setSclass(widthSclass);
						// LESCO UI 10 Jump Bar: this box is the scroll target of the table section's link
						customTablePlaceholder.setAttribute(LESCO_JUMP_TAB, customTableGridTab);
						// LESCO UI 13 Fill Window Height: the first table section set so becomes the fill box (full
						// width; its height is set in the browser by LESCO_FILL_SCRIPT, the table scrolls inside it)
						// (UI 24: only a table shown by its display logic, e.g. MR Keypunch / MR View Details: General or MDI)
						if (lescoFillGridTab == null && LescoTestingPage.tableMaxHeight(customTableGridTab) == 0
								&& ADTabpanel.isLescoFillHeightTab(customTableGridTab)
								&& customTableGridTab.isDisplayed()) {
							lescoFillGridTab = customTableGridTab;
							customTablePlaceholder.setStyle(ADTabpanel.LESCO_CV_SECTION_STYLE
									+ "padding: 8px 10px; display: flex; flex-direction: column; overflow: hidden; "
									+ "height: 300px; background: " + ADTabpanel.lescoSectionBackground(customTableGridTab) + ";");
							customTablePlaceholder.setSclass("lesco-cv-fillbox");
						}
					}
					if (lescoNlTable != null) {
						LescoTestingPage.GroupBox lescoNlBox = LescoTestingPage.groupBox(customTableGridTab, lescoNlTable);
						LayoutUtils.addSclass("lesco-nl-tbl", customTablePlaceholder);
						lescoNlBox.body().appendChild(customTablePlaceholder);
						consolidatedLayout.appendChild(lescoNlBox.root());
					} else
					consolidatedLayout.appendChild(customTablePlaceholder);
					// Register for batch build — fired in a single echo event after the loop
					pendingMultiRowBuilds.add(new Object[]{customTablePlaceholder, customTableGridTab});
					// Remembered so refreshConsolidatedMultiRowTables() can rebuild this snapshot
					// later, when the header record changes after the window is already open
					// (the build above only ever runs once, at Consolidated View entry).
					((org.zkoss.zk.ui.Component) tabPanel).setAttribute(
							"consolidated.multirow.placeholder", customTablePlaceholder);

					// Both scripts below only matter for Table 1 (GridView's own ROD/scroll
					// rebinding and Borderlayout height measurement), which is hidden now --
					// commented out along with the rest of Table 1's setup above.
					/*
					if (gridView != null && gridView.getListbox() != null) {
						// On a tab's very first switch into Consolidated View, the Grid widget
						// binds/computes its ROD render batch and internal scroll wiring against
						// whatever the parent's layout happens to be in that same response --
						// before the browser has settled the new height/sizing applied above.
						// Confirmed by hand: simply opening DevTools (which forces a viewport
						// resize) made every row appear correctly even with no other change.
						// Toggling away and back to Consolidated View has the same effect because
						// the Grid widget is by then already bound from a prior, settled layout.
						// Dispatch a synthetic window resize once the browser has had a chance to
						// lay out the new DOM, so the widget recomputes itself the first time too.
						String gridUuid = gridView.getListbox().getUuid();
						String resizeScript =
								"setTimeout(function(){" +
										"  try { window.dispatchEvent(new Event('resize')); } catch (e) {}" +
										"  var w = zk.Widget.$('#" + gridUuid + "');" +
										"  if (w && w.onSize_) w.onSize_();" +
										"}, 250);";
						org.zkoss.zk.ui.util.Clients.response(new org.zkoss.zk.au.out.AuScript(resizeScript));
					}
					if (!manyRecords && gridView != null) {
						// The Borderlayout backing this ADTabpanel can't size itself to content
						// the way a Vlayout can -- it needs an explicit pixel height to lay out
						// its regions. Measure the GridView's actual rendered height client-side
						// (after the browser has laid out the rows) and apply that, then ask the
						// Borderlayout widget to recompute, the same technique already used for
						// single-row tabs above.
						String panelUuid = ((org.zkoss.zk.ui.Component) tabPanel).getUuid();
						String gridUuid = gridView.getUuid();
						// A single fixed-delay measurement races against row rendering: more
						// rows take longer to lay out, so a grid like a 10-record tab can still
						// be growing at the 200ms mark, locking in a too-small height and
						// clipping the last rows (and the horizontal scrollbar along with them).
						// Poll instead, and only apply once the measured height has stopped
						// changing between two consecutive checks (or after a safety cap).
						String script =
								"(function(){" +
										"  var attempts = 0, maxAttempts = 30, lastH = -1;" +
										"  var apply = function(h){" +
										"    var w = zk.Widget.$('#" + panelUuid + "');" +
										"    if (w) {" +
										"      w.setHeight((h + 4) + 'px');" +
										"      if (w.onSize_) w.onSize_();" +
										"    }" +
										"  };" +
										"  var check = function(){" +
										"    var gridEl = jq('#" + gridUuid + "');" +
										"    if (gridEl.length) {" +
										"      var h = gridEl.outerHeight(true);" +
										"      if (h > 0 && h === lastH) { apply(h); return; }" +
										"      lastH = h;" +
										"    }" +
										"    attempts++;" +
										"    if (attempts < maxAttempts) {" +
										"      setTimeout(check, 100);" +
										"    } else if (lastH > 0) {" +
										"      apply(lastH);" +
										"    }" +
										"  };" +
										"  setTimeout(check, 100);" +
										"})();";
						org.zkoss.zk.ui.util.Clients.response(new org.zkoss.zk.au.out.AuScript(script));
					}
					*/
					if (tabPanel instanceof ADTabpanel)
						((ADTabpanel) tabPanel).setConsolidatedReadOnly(true);
					// Already activated above (before the height/scroll decisions were made).
				}

			}

			// LESCO UI 10: Window UI Customization "Show Jump Bar" -> links to every section at the top
			if (headerTabParam != null && headerTabParam.getGridTab() != null
					&& ADTabpanel.isLescoJumpBarWindow(headerTabParam.getGridTab().getAD_Window_ID()))
				addLescoJumpBar(headerTabParam);

			// LESCO UI 13: Fill Window Height -> the browser sizes the fill box on every resize.
			// LESCO UI 19: started only after the tables are built (onBuildAllConsolidatedTables below); started here
			// it ran before the table existed and on the first open (normal view) the table stayed empty until F5.
			final GridTab lescoFillTabAtEntry = lescoFillGridTab;
			final String lescoFillLayoutUuid = consolidatedLayout.getUuid();

			// 2026-07-06
			// Ahmad Raza: One echo event processes all pending Multi Row table builds together.
			// Events.echoEvent() defers execution to after the current AU response is sent,
			// giving ZK time to render the placeholders in the browser before the table HTML
			// is inserted. Inside the listener, each GridTab is polled (up to 1 s) until its
			// background data load finishes, then buildConsolidatedCustomTable() is called.
			if (!pendingMultiRowBuilds.isEmpty()) {
				consolidatedLayout.addEventListener("onBuildAllConsolidatedTables",
						new EventListener<Event>() {
							@Override
							public void onEvent(Event event) throws Exception {
								consolidatedLayout.removeEventListener("onBuildAllConsolidatedTables", this);
								for (Object[] entry : pendingMultiRowBuilds) {
									Div placeholder = (Div) entry[0];
									GridTab gt = (GridTab) entry[1];
									// Keep polling only while there's still a real reason to
									// expect more rows: either the query hasn't been issued yet
									// (!isOpen()), or its background loader is still running.
									// A genuinely empty result has isOpen()==true and
									// isLoading()==false from the start, so this exits immediately.
									// LESCO UI 19: up to 3 s (was 1 s; no browser round trip before the build any more)
									for (int attempt = 0; attempt < 60 && gt.getRowCount() == 0
											&& (!gt.isOpen()
													|| (gt.getTableModel() != null
															&& gt.getTableModel().isLoading()));
											attempt++) {
										Thread.sleep(50);
									}
									// LESCO UI 19: an error in one table is logged and does not stop the other tables
									try {
										// LESCO UI 26: a table hidden by its tab display logic (MDI for a General batch) is not built
										if (!lescoShowTableBox(placeholder, gt))
											continue;
										placeholder.appendChild(buildConsolidatedCustomTable(gt));
										LescoTestingPage.refreshPeeks(gt.getWindowNo()); // UI plan: "2 meters" in the closed box title
									} catch (RuntimeException ex) {
										lescoLog.log(java.util.logging.Level.SEVERE,
												"LESCO UI 19 table build failed for " + gt.getName(), ex);
									}
									// LESCO UI 19: the fill box is drawn again in full with its table (what F5 did)
									if (gt == lescoFillTabAtEntry)
										placeholder.invalidate();
								}
								// LESCO UI 19: now size the fill box (after the table is in; an error in it cannot stop the page)
								if (lescoFillTabAtEntry != null)
									lescoStartFillHeight(lescoFillLayoutUuid);
								org.zkoss.zk.ui.util.Clients.evalJavaScript(LESCO_RESIZE_HANDLES_SCRIPT);
								// LESCO UI 19: the browser checks that every table box really shows its table
								lescoCheckTablesInBrowser(lescoFillLayoutUuid);
							}
						});
				// LESCO UI 19: a table box still empty in the browser (first open after login) -> drawn again
				final org.zkoss.zul.Vlayout lescoLayoutAtEntry = consolidatedLayout;
				lescoLayoutAtEntry.addEventListener(ON_LESCO_TABLES_MISSING,
						ev -> lescoRepairTables(lescoLayoutAtEntry, pendingMultiRowBuilds, lescoFillTabAtEntry, ev.getData()));
				// LESCO UI 19: built in this same request (posted event, low priority = after the tab activations), no
				// browser round trip: the echo event (Events.echoEvent) was sometimes lost on the first open, the
				// table was then never built ("build scheduled" in the log, no "build started"; F5 showed it)
				Events.postEvent(-100, new Event("onBuildAllConsolidatedTables", consolidatedLayout, null));
			}

			tabbox.setVisible(false);
//			{
				// Activating each stacked tab above (each one's listPanel.activate(gridTab) /
				// dynamicDisplay/current-row restore in CompositeADTabbox.onActivateDetail) can
				// focus or scroll its own row into view -- with several tabs activating in
				// sequence, whichever one activates/settles last "wins", leaving the page
				// scrolled down to it instead of staying at the top. Force the scroll position
				// back to the top once everything has settled.
//				String layoutUuid = consolidatedLayout.getUuid();
//				String scrollTopScript =
//					"setTimeout(function(){" +
//					"  var el = jq('#" + layoutUuid + "');" +
//					"  var sc = el.closest('.z-borderlayout-center, .z-panelchildren, .z-window-content, .z-div')." +
//					"            filter(function(){ return this.scrollHeight > this.clientHeight; }).first();" +
//					"  if (sc.length) sc.scrollTop(0); else el.closest('*').scrollTop(0);" +
//					"  window.scrollTo(0, 0);" +
//					"}, 400);";
//				org.zkoss.zk.ui.util.Clients.response(new org.zkoss.zk.au.out.AuScript(scrollTopScript));
//			}

			String layoutUuid = consolidatedLayout.getUuid();
			String scrollTopScript =
					"setTimeout(function(){" +
							"  var el = zk.Widget.$('#" + layoutUuid + "');" +
							"  if (el && el.$n()) {" +
							"    el.$n().scrollTop = 0;" +
							"  }" +
							"  window.scrollTo(0, 0);" +
							"}, 100);";
			org.zkoss.zk.ui.util.Clients.response(new org.zkoss.zk.au.out.AuScript(scrollTopScript));
		} else {
			if (consolidatedLayout == null) return;

			ADTabpanel headerADTab = (headerTabParam instanceof ADTabpanel)
					? (ADTabpanel) headerTabParam : null;

			// Find the header form div before detaching anything
			org.zkoss.zk.ui.Component headerFormDiv = null;
			for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
				if (Boolean.TRUE.equals(c.getAttribute("consolidated.header.div"))) {
					headerFormDiv = c;
					break;
				}
			}
			// Detach headerFormDiv from consolidatedLayout (not yet restored to CENTER)
			if (headerFormDiv != null) {
				if (headerADTab != null)
					headerADTab.exitConsolidated3ColLayout();
				headerFormDiv.detach();
				if (headerFormDiv instanceof org.zkoss.zk.ui.HtmlBasedComponent)
					ZKUpdateUtil.setVflex((org.zkoss.zk.ui.HtmlBasedComponent) headerFormDiv, "1");
			}
			if (headerADTab != null)
				headerADTab.setConsolidatedReadOnly(false);

			// Move child panels back into their original Tabpanel slots
			List<IADTabpanel> panels = new ArrayList<>();
			for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
				if (c instanceof IADTabpanel)
					panels.add((IADTabpanel) c);
			}
			for (IADTabpanel tabPanel : panels) {
				Object idxAttr = ((org.zkoss.zk.ui.Component) tabPanel)
						.getAttribute("consolidated.tab.index");
				int tabIndex = idxAttr instanceof Integer ? (Integer) idxAttr : 0;
				((org.zkoss.zk.ui.Component) tabPanel).detach();
				((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setHeight(null);
				ZKUpdateUtil.setVflex((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel, "1");
				org.adempiere.webui.adwindow.GridView gridView = tabPanel.getGridView();
				if (gridView != null) {
					gridView.setHeight(null);
					ZKUpdateUtil.setVflex(gridView, "1");
					if (gridView.getListbox() != null) {
						gridView.getListbox().setHeight(null);
						ZKUpdateUtil.setVflex(gridView.getListbox(), "1");
					}
					// Restore normal detail-pane paging (smaller page size) now that this
					// tab is back in its own South detail area instead of the consolidated grid.
					gridView.setDetailPaneMode(true, tabPanel.getGridTab());
					// applyConsolidatedColumnSizing(false) and the sclass restore below are
					// commented out along with their entry-side counterparts (Table 1's
					// column sizing/edit-icon setup) -- restoring an attribute entry no longer
					// sets would otherwise incorrectly clear the grid's sclass on every exit.
					/*
					gridView.applyConsolidatedColumnSizing(false);
					if (gridView.getListbox() != null) {
						org.zkoss.zul.Grid mrGrid = gridView.getListbox();
						Object originalGridSclass = mrGrid.getAttribute("consolidated.grid.original.sclass");
						mrGrid.setSclass(originalGridSclass instanceof String ? (String) originalGridSclass : null);
						mrGrid.removeAttribute("consolidated.grid.original.sclass");
					}
					*/
				}
				if (tabPanel instanceof ADTabpanel)
					((ADTabpanel) tabPanel).setConsolidatedReadOnly(false);
				if (Boolean.TRUE.equals(((org.zkoss.zk.ui.Component) tabPanel).getAttribute(CONSOLIDATED_FORCED_GRID))) {
					// LESCO: Single Row tab of LESCO_CV_GRID_TABLES: back to its form view
					if (tabPanel.isGridView())
						tabPanel.switchRowPresentation();
					((org.zkoss.zk.ui.Component) tabPanel).removeAttribute(CONSOLIDATED_FORCED_GRID);
				} else if (tabPanel.getGridTab().isSingleRow() && !tabPanel.isGridView())
					tabPanel.switchRowPresentation();
				((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setVisible(true);
				// Only multi-row tabs had their style force-hidden on entry (marked via
				// "consolidated.tabpanel.style.hidden") -- restore only if that marker is
				// present, so single-row tabs (never hidden this way) don't have their
				// untouched style wiped here. Checking the marker rather than the stored
				// original-style value itself, since that value can legitimately be null
				// (tab had no style before hiding), which would be indistinguishable from
				// "never hidden" if used as the presence check.
				if (Boolean.TRUE.equals(((org.zkoss.zk.ui.Component) tabPanel)
						.getAttribute("consolidated.tabpanel.style.hidden"))) {
					Object tabPanelHideOriginalStyleRestore = ((org.zkoss.zk.ui.Component) tabPanel)
							.getAttribute("consolidated.tabpanel.original.style");
					((org.zkoss.zk.ui.HtmlBasedComponent) tabPanel).setStyle(
							tabPanelHideOriginalStyleRestore instanceof String
									? (String) tabPanelHideOriginalStyleRestore : null);
					((org.zkoss.zk.ui.Component) tabPanel).removeAttribute("consolidated.tabpanel.original.style");
					((org.zkoss.zk.ui.Component) tabPanel).removeAttribute("consolidated.tabpanel.style.hidden");
				}
				if (tabIndex < tabbox.getTabpanels().getChildren().size())
					tabbox.getTabpanel(tabIndex).appendChild((org.zkoss.zk.ui.Component) tabPanel);
			}
			// Restore form content divs for form-view (single-row) tabs.
			// These panels were never detached from their tabpanel — only their form
			// content div was moved into consolidatedLayout.
			List<org.zkoss.zk.ui.Component> formDivs = new ArrayList<>();
			for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
				if (c.getAttribute("consolidated.form.div") instanceof Integer)
					formDivs.add(c);
			}
			for (org.zkoss.zk.ui.Component formDiv : formDivs) {
				int tabIndex = (Integer) formDiv.getAttribute("consolidated.form.div");
				IADTabpanel tabPanel = getADTabpanel(tabIndex);
				if (tabPanel instanceof ADTabpanel) {
					((ADTabpanel) tabPanel).exitConsolidated3ColLayout();
					if (formDiv instanceof org.zkoss.zk.ui.HtmlBasedComponent)
						ZKUpdateUtil.setVflex((org.zkoss.zk.ui.HtmlBasedComponent) formDiv, "1");
					// Re-attach listPanel before moving formDiv back to CENTER so its
					// "gridView" ID is registered in the child ADTabpanel's IdSpace.
					Object lp = formDiv.getAttribute("consolidated.form.div.listpanel");
					if (lp instanceof org.zkoss.zk.ui.Component)
						formDiv.appendChild((org.zkoss.zk.ui.Component) lp);
					formDiv.detach();
					((ADTabpanel) tabPanel).restoreFormContentDiv(formDiv);
					((ADTabpanel) tabPanel).setConsolidatedReadOnly(false);
				}
			}

			// Restore header form content to CENTER before making formContainer visible
			if (headerFormDiv != null && headerADTab != null)
				headerADTab.restoreFormContentDiv(headerFormDiv);
			consolidatedLayout.detach();
			consolidatedLayout = null;
			tabbox.setVisible(true);
			if (headerADTab != null) {
				headerADTab.setFormContainerVisible(true);
				// Rebuild the South so ZK sends a clean DOM-remove + DOM-insert pair.
				headerADTab.refreshSouthVisibility();
				// Schedule a second invalidate via echo so it fires AFTER the browser
				// has processed this response and the outer layout has settled.
				// That guarantees _doSyncSize() sees the real pixel height and positions
				// the "Detail record" slide-tab correctly.
				org.zkoss.zk.ui.event.Events.echoEvent(
						"onRestoreDetailPane",
						(org.zkoss.zk.ui.Component) headerADTab,
						null);
			}
		}
	}

	/** 2026-07-06
	 *
	 * Ahmad Raza: Builds a lightweight plain-HTML table for a Multi Row Layout tab in Consolidated View.
	 * <p>
	 * ZK's own {@link GridView} widget is hidden (not removed) when entering Consolidated View;
	 * this method builds a simple {@code <table>/<tr>/<td>} structure that replaces it visually.
	 * Using plain HTML sidesteps GridView's ROD (Render-on-Demand) complexity, frozen-column
	 * wiring, and hflex/width property conflicts that made the GridView approach unreliable.
	 * </p>
	 * <p>
	 * Only columns with both {@code IsDisplayed=Y} and {@code IsDisplayedGrid=Y} are included.
	 * YesNo fields render as disabled checkboxes; Button fields render as disabled buttons;
	 * all other fields render as plain text. Alternating row background shading is applied.
	 * Column headers are word-wrapped and sized via {@link #getConsolidatedCustomTableColumnWidth}.
	 * Drag-to-resize handles are injected client-side via JavaScript after the table is appended.
	 * </p>
	 * @param gridTab source of columns ({@link GridTab#getFields()}) and row data
	 * @return a Div wrapping the table, ready to append into consolidatedLayout
	 *
	 * END
	 */
	private org.zkoss.zk.ui.Component buildConsolidatedCustomTable(GridTab gridTab) {
		Div wrapper = new Div();
		// LESCO: YesNo columns that stay editable in this table (AD_SysConfig LESCO_CV_EDITABLE_COLUMNS); empty = none = old behaviour
		final List<String> editableColumns = getConsolidatedEditableColumns();
		// Plain block-level wrapper (logically 100% wide, but invisible -- no border or
		// background of its own) whose only job is clipping: max-width:100% + overflow-x:auto
		// means it shows exactly one scrollbar, and only when the table inside is actually
		// wider than the available space. The table itself (width:auto below) sizes to its
		// own columns and carries the visible border, so a narrow table's visible box hugs
		// its real content width with no trailing blank space, regardless of the wrapper's
		// own (invisible) full width.
		wrapper.setStyle("max-width: 100%; overflow-x: auto; margin: 8px 16px;");
		// LESCO UI 11 Max Height: a longer table scrolls inside this wrapper (same box as the side scroll, so the
		// header row below can stay on top); 0 = no limit = old behaviour
		// LESCO UI 13 Fill Window Height: the wrapper takes all the height of the fill box and scrolls (wins over Max Height)
		final boolean fill = gridTab != null && gridTab == lescoFillGridTab;
		int limit = ADTabpanel.lescoSectionMaxHeight(gridTab);
		if (limit == 0)
			limit = LescoTestingPage.tableMaxHeight(gridTab); // LESCO testing page: only the page and long tables scroll
		final int maxHeight = fill ? 0 : limit;
		if (fill)
			wrapper.setStyle("max-width: 100%; overflow: auto; margin: 0 6px; flex: 1 1 auto; min-height: 0;");
		else if (maxHeight > 0)
			wrapper.setStyle("max-width: 100%; overflow: auto; margin: 8px 16px; max-height: " + maxHeight + "px;");
		// the header row stays on top while the rows scroll inside the wrapper
		final boolean stickyHeader = fill || maxHeight > 0;
		// LESCO UI 13: a scrolling table keeps its scroll position when it is rebuilt after a tick in a checkbox
		// (the box around it remembers the position; a rebuild for new data, marked data-lesco-reset, starts at the top)
		if (stickyHeader)
			wrapper.setWidgetListener("onBind", "var n=this.$n();if(!n)return;var p=n.parentNode;if(!p)return;"
					+ "if(n.getAttribute('data-lesco-reset'))p.lescoTop=0;else if(p.lescoTop)n.scrollTop=p.lescoTop;"
					+ "n.addEventListener('scroll',function(){if(n.parentNode)n.parentNode.lescoTop=n.scrollTop;});");

		// LESCO UI 26: a big read-only table (e.g. MR View Details, 1654 rows x 27 columns) as one HTML block: one component
		// instead of about 90,000 (a cell and a label for each value), same look
		if (isLescoFastTable(gridTab, editableColumns)) {
			org.zkoss.zul.Html html = new org.zkoss.zul.Html();
			html.setContent(lescoFastTableHtml(gridTab, stickyHeader));
			html.setWidgetListener("onBind", LESCO_FAST_TABLE_REST_SCRIPT);
			wrapper.appendChild(html);
			return wrapper;
		}

		final boolean testingPage = LescoTestingPage.tableMaxHeight(gridTab) > 0; // LESCO testing page
		Table table = new Table();
		table.setSclass("consolidated-custom-table");
		table.setStyle("border-collapse: collapse; width: auto; border: 1px solid #c8c8c8; "
				+ "border-radius: 3px; box-sizing: border-box;");

		// Both "Displayed" (IsDisplayed) and "Displayed Grid" (IsDisplayedGrid) must be on
		// for a column to appear here -- e.g. Active/Tenant/Organization have IsDisplayed=N
		// and are correctly hidden, while "MR Meter Reading" has both on and shows.
		List<GridField> fields = new ArrayList<>();
		for (GridField f : gridTab.getFields()) {
			if (f.isDisplayed() && f.isDisplayedGrid() && !f.isToolbarOnlyButton())
				fields.add(f);
		}

		Tr headerRow = new Tr();
		for (GridField field : fields) {
			Td th = new Td();
			int widthPx = testingPage ? 0 : getConsolidatedCustomTableColumnWidth(field, gridTab); // 0 = fits its content
			th.setStyle("background: #eef3fa; border: 1px solid #c8c8c8; padding: 4px 8px; "
					+ "font-weight: 600; font-size: 12px; text-align: center; white-space: nowrap; "
					+ "width: " + widthPx + "px; min-width: " + widthPx + "px; box-sizing: border-box; "
					// LESCO UI 11: with Max Height the header row stays on top while the rows scroll (sticky is
					// positioned too, so the column resize handle inside keeps working)
					+ (stickyHeader ? "position: sticky; top: 0; z-index: 2; " : "position: relative; ")
					+ "user-select: none;");
			String header = field.getHeader();
			if (testingPage && "-".equals(header))
				header = "Select"; // the tick column of the queues has no name
			if (header != null) {
				String[] words = header.trim().split("\\s+");
				for (int w = 0; w < words.length; w++) {
					th.appendChild(new org.zkoss.zul.Label(words[w]));
					if (w < words.length - 1)
						th.appendChild(new Br());
				}
			}
			headerRow.appendChild(th);
		}
		table.appendChild(headerRow);

		int rowCount = gridTab.getRowCount();
		for (int r = 0; r < rowCount; r++) {
			Tr row = new Tr();
			row.setStyle((r % 2 == 0 ? "background: #fff;" : "background: #f7f9fb;") + " height: 16px;");
			for (GridField field : fields) {
				Td td = new Td();
				Object value = gridTab.getValue(r, field.getColumnName());
				if (field.getDisplayType() == org.compiere.util.DisplayType.YesNo) {
					td.setStyle("border: 1px solid #e0e0e0; padding: 0 8px; "
							+ "text-align: center; box-sizing: border-box;");
					boolean checked = value instanceof Boolean ? (Boolean) value
							: "Y".equals(value) || "true".equalsIgnoreCase(String.valueOf(value));
					org.zkoss.zul.Checkbox checkbox = new org.zkoss.zul.Checkbox();
					checkbox.setChecked(checked);
					if (isConsolidatedEditableCell(editableColumns, gridTab, field, r)) {
						// LESCO: opt-in editable cell (AD ReadOnlyLogic evaluated for this row)
						checkbox.setStyle("vertical-align: middle; margin: 2px 0;");
						final int rowIndex = r;
						checkbox.addEventListener(Events.ON_CHECK,
								ev -> onConsolidatedCheck(gridTab, field, wrapper, checkbox, rowIndex));
					} else {
						checkbox.setDisabled(true);
						checkbox.setStyle("transform: scale(0.2); vertical-align: middle; margin: 2px 0;");
					}
					td.appendChild(checkbox);
				} else if (field.getDisplayType() == org.compiere.util.DisplayType.Button) {
					td.setStyle("border: 1px solid #e0e0e0; padding: 0 8px; "
							+ "text-align: center; box-sizing: border-box;");
					org.zkoss.zul.Button button = new org.zkoss.zul.Button(field.getHeader());
					button.setDisabled(true);
					button.setStyle("height: 13px; min-height: 13px; line-height: 11px; "
							+ "padding: 0 4px; font-size: 8px; margin: 2px 0;");
					td.appendChild(button);
				} else {
					td.setStyle("border: 1px solid #e0e0e0; padding: 0 8px; font-size: 10px; "
							+ "white-space: nowrap; box-sizing: border-box;");
					td.appendChild(new org.zkoss.zul.Label(value != null ? String.valueOf(value) : ""));
				}
				row.appendChild(td);
			}
			table.appendChild(row);
		}
		// LESCO testing page: an empty table shows three empty lines
		for (int r = rowCount; testingPage && rowCount == 0 && r < 3; r++) {
			Tr row = new Tr();
			for (int c = 0; c < fields.size(); c++) {
				Td td = new Td();
				td.setStyle("border: 1px solid #dbe2ea; height: 20px;");
				row.appendChild(td);
			}
			table.appendChild(row);
		}

		wrapper.appendChild(table);
		return wrapper;
	}

	/** LESCO UI 26: from this number of rows a table is drawn as one HTML block */
	private static final int LESCO_FAST_TABLE_MIN_ROWS = 200;

	/** LESCO UI 26: rows drawn at once; the other rows wait in a template element (the browser does not draw it) */
	private static final int LESCO_FAST_TABLE_FIRST_ROWS = 100;

	/** LESCO UI 26: browser: the window is shown with the first rows, then the other rows are added (all of them, one step) */
	private static final String LESCO_FAST_TABLE_REST_SCRIPT = "var n=this.$n();if(!n)return;setTimeout(function(){"
			+ "var t=n.querySelector('template.lesco-ft-rest'),b=n.querySelector('table.lesco-ft tbody');"
			+ "if(t&&b){b.appendChild(t.content);t.parentNode.removeChild(t);}},250);";

	/**
	 * LESCO UI 26: big table of a LESCO_CV_FAST_TABLE_WINDOWS window without button column and without clickable tick boxes.
	 * LESCO UI 27: a column of LESCO_CV_EDITABLE_COLUMNS counts only if a row of it can really be ticked (MR Keypunch: Overlook is
	 * read-only in the General table).
	 */
	private boolean isLescoFastTable(GridTab gridTab, List<String> editableColumns) {
		if (gridTab.getRowCount() < LESCO_FAST_TABLE_MIN_ROWS || !ADTabpanel.isLescoFastTableWindow(gridTab.getAD_Window_ID()))
			return false;
		for (GridField f : gridTab.getFields()) {
			if (!f.isDisplayed() || !f.isDisplayedGrid() || f.isToolbarOnlyButton())
				continue;
			if (f.getDisplayType() == org.compiere.util.DisplayType.Button)
				return false;
			if (f.getDisplayType() == org.compiere.util.DisplayType.YesNo
					&& editableColumns.contains((gridTab.getTableName() + "." + f.getColumnName()).toUpperCase())) {
				for (int r = 0; r < gridTab.getRowCount(); r++) {
					if (isConsolidatedEditableCell(editableColumns, gridTab, f, r))
						return false;
				}
			}
		}
		return true;
	}

	/**
	 * LESCO UI 26: the same table as buildConsolidatedCustomTable (columns, widths, colours, z-label / z-checkbox markup) as
	 * HTML text. The cell styles are CSS classes here, so the page stays small. Every value is escaped.
	 */
	private String lescoFastTableHtml(GridTab gridTab, boolean stickyHeader) {
		List<GridField> fields = new ArrayList<>();
		for (GridField f : gridTab.getFields()) {
			if (f.isDisplayed() && f.isDisplayedGrid() && !f.isToolbarOnlyButton())
				fields.add(f);
		}
		int rowCount = gridTab.getRowCount();
		StringBuilder sb = new StringBuilder(rowCount * fields.size() * 45 + 4000);
		sb.append("<style>.lesco-ft tr.e{background:#fff;height:16px;}.lesco-ft tr.o{background:#f7f9fb;height:16px;}"
				+ ".lesco-ft td.t{border:1px solid #e0e0e0;padding:0 8px;font-size:10px;white-space:nowrap;box-sizing:border-box;}"
				+ ".lesco-ft td.y{border:1px solid #e0e0e0;padding:0 8px;text-align:center;box-sizing:border-box;}"
				+ ".lesco-ft td.y .z-checkbox{transform:scale(0.2);vertical-align:middle;margin:2px 0;}</style>");
		sb.append("<table class=\"consolidated-custom-table lesco-ft\" style=\"border-collapse: collapse; width: auto; "
				+ "border: 1px solid #c8c8c8; border-radius: 3px; box-sizing: border-box;\"><tr>");
		for (GridField field : fields) {
			int widthPx = LescoTestingPage.tableMaxHeight(gridTab) > 0 ? 0 : getConsolidatedCustomTableColumnWidth(field, gridTab);
			sb.append("<td style=\"background: #eef3fa; border: 1px solid #c8c8c8; padding: 4px 8px; font-weight: 600; "
					+ "font-size: 12px; text-align: center; white-space: nowrap; width: ").append(widthPx)
					.append("px; min-width: ").append(widthPx).append("px; box-sizing: border-box; ")
					.append(stickyHeader ? "position: sticky; top: 0; z-index: 2; " : "position: relative; ")
					.append("user-select: none;\">");
			if (field.getHeader() != null) {
				String[] words = field.getHeader().trim().split("\\s+");
				for (int w = 0; w < words.length; w++) {
					if (w > 0)
						sb.append("<br/>");
					sb.append("<span class=\"z-label\">");
					lescoAppendEscaped(sb, words[w]);
					sb.append("</span>");
				}
			}
			sb.append("</td>");
		}
		sb.append("</tr>");
		int[] columns = new int[fields.size()];
		boolean[] yesNo = new boolean[fields.size()];
		for (int c = 0; c < columns.length; c++) {
			columns[c] = gridTab.getTableModel().findColumn(fields.get(c).getColumnName());
			yesNo[c] = fields.get(c).getDisplayType() == org.compiere.util.DisplayType.YesNo;
		}
		for (int r = 0; r < rowCount; r++) {
			if (r == LESCO_FAST_TABLE_FIRST_ROWS)
				sb.append("</table><template class=\"lesco-ft-rest\">");
			sb.append(r % 2 == 0 ? "<tr class=\"e\">" : "<tr class=\"o\">");
			for (int c = 0; c < columns.length; c++) {
				Object value = columns[c] == -1 ? null : gridTab.getTableModel().getValueAt(r, columns[c]);
				if (yesNo[c]) {
					boolean checked = value instanceof Boolean ? (Boolean) value
							: "Y".equals(value) || "true".equalsIgnoreCase(String.valueOf(value));
					// markup of a disabled ZK checkbox (default mold)
					sb.append("<td class=\"y\"><span class=\"z-checkbox z-checkbox-default ")
							.append(checked ? "z-checkbox-on" : "z-checkbox-off")
							.append(" z-checkbox-disabled\"><input type=\"checkbox\" disabled=\"disabled\"")
							.append(checked ? " checked=\"checked\"" : "")
							.append("/><label class=\"z-checkbox-mold\"></label><label class=\"z-checkbox-content\"></label></span></td>");
				} else if (value == null) {
					sb.append("<td class=\"t\"></td>");
				} else {
					sb.append("<td class=\"t\"><span class=\"z-label\">");
					lescoAppendEscaped(sb, String.valueOf(value));
					sb.append("</span></td>");
				}
			}
			sb.append("</tr>");
		}
		sb.append(rowCount > LESCO_FAST_TABLE_FIRST_ROWS ? "</template>" : "</table>");
		return sb.toString();
	}

	/** LESCO UI 26: value as HTML text */
	private static void lescoAppendEscaped(StringBuilder sb, String text) {
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			switch (ch) {
			case '<': sb.append("&lt;"); break;
			case '>': sb.append("&gt;"); break;
			case '&': sb.append("&amp;"); break;
			case '"': sb.append("&quot;"); break;
			case '\'': sb.append("&#39;"); break;
			default: sb.append(ch);
			}
		}
	}

	/** LESCO UI 13: the table section that fills the window height in the current Consolidated View, null = none */
	private GridTab lescoFillGridTab = null;

	/** LESCO UI 19: logger for the table box repair */
	private static final org.compiere.util.CLogger lescoLog = org.compiere.util.CLogger.getCLogger(DetailPane.class);

	/** LESCO UI 19: event sent by the browser when a table box of the Consolidated View is still empty */
	private static final String ON_LESCO_TABLES_MISSING = "onLescoTablesMissing";

	/** LESCO UI 19: client attribute that marks a table box (multi-row placeholder) for the browser check */
	private static final String LESCO_TABLE_BOX_ATTR = "data-lesco-tblbox";

	/** Column resize handles on the custom tables (drag the right edge of a header cell); runs once per table */
	private static final String LESCO_RESIZE_HANDLES_SCRIPT = "(function(){"
			+ "var tables=document.querySelectorAll('.consolidated-custom-table:not([data-resize-init])');"
			+ "tables.forEach(function(table){"
			+ "table.setAttribute('data-resize-init','1');"
			+ "var headers=table.querySelectorAll('tr:first-child td');"
			+ "headers.forEach(function(th,colIdx){"
			+ "var handle=document.createElement('div');"
			+ "handle.style.cssText='position:absolute;right:0;top:0;width:6px;height:100%;cursor:col-resize;z-index:2;';"
			+ "th.appendChild(handle);"
			+ "handle.addEventListener('mousedown',function(e){"
			+ "e.preventDefault();"
			+ "var startX=e.pageX,startW=th.offsetWidth;"
			+ "function onMove(e){"
			+ "var w=Math.max(30,startW+(e.pageX-startX));"
			+ "table.querySelectorAll('tr').forEach(function(row){"
			+ "var cells=row.querySelectorAll('td');"
			+ "if(cells[colIdx]){cells[colIdx].style.width=w+'px';cells[colIdx].style.minWidth=w+'px';}"
			+ "});"
			+ "}"
			+ "function onUp(){document.removeEventListener('mousemove',onMove);document.removeEventListener('mouseup',onUp);}"
			+ "document.addEventListener('mousemove',onMove);"
			+ "document.addEventListener('mouseup',onUp);"
			+ "});"
			+ "});"
			+ "});"
			+ "})();";

	/** LESCO UI 19: start the Fill Window Height sizing in the browser (an error in it cannot stop the page) */
	private static void lescoStartFillHeight(String layoutUuid) {
		org.zkoss.zk.ui.util.Clients.evalJavaScript("setTimeout(function(){try{" + LESCO_FILL_SCRIPT
				+ "window.lescoCvFillWatch('" + layoutUuid + "');}catch(e){if(window.console)console.warn('LESCO fill height',e);}},0);");
	}

	/**
	 * LESCO UI 19: the browser looks at every shown table box of the Consolidated View 0.8 s and 2.5 s after the build;
	 * if one has no table, it sends ON_LESCO_TABLES_MISSING to the layout (the server then draws the boxes again).
	 * On the first open after login the table was built on the server but stayed empty in the browser until F5.
	 */
	private static void lescoCheckTablesInBrowser(String layoutUuid) {
		// a box is "bad" if it is shown but has no table or the table is not visible (height < 4px); only then the browser
		// reports to the server (with what it has, for the log line of the repair)
		org.zkoss.zk.ui.util.Clients.evalJavaScript("(function(){var c=function(n){try{"
				+ "var L=document.getElementById('" + layoutUuid + "');if(!L)return;var bad=false,info=[];"
				+ "L.querySelectorAll('[" + LESCO_TABLE_BOX_ATTR + "]').forEach(function(b){"
				+ "var t=b.querySelector('.consolidated-custom-table');var w=t?t.parentNode:null;"
				+ "var bh=b.getBoundingClientRect().height,th=t?t.getBoundingClientRect().height:-1;"
				+ "var ts=t?getComputedStyle(t):null,ws=w?getComputedStyle(w):null;"
				+ "info.push('box h='+Math.round(bh)+' shown='+(b.offsetParent!==null)+' kids='+b.children.length"
				+ "+' table='+(t?'yes':'no')+' tableH='+Math.round(th)+' trs='+(t?t.querySelectorAll('tr').length:0)"
				+ "+' tableDisp='+(ts?ts.display+'/'+ts.visibility:'-')"
				+ "+' wrapH='+(w?Math.round(w.getBoundingClientRect().height):-1)+' wrapTop='+(w?w.scrollTop:-1)"
				+ "+' wrapDisp='+(ws?ws.display+'/'+ws.visibility:'-'));"
				+ "if(b.offsetParent!==null&&(!t||th<4))bad=true;});"
				+ "var wg=zk.Widget.$(L);if(wg&&bad)zAu.send(new zk.Event(wg,'" + ON_LESCO_TABLES_MISSING
				+ "',{bad:bad,check:n,info:info.join(' | ')},{toServer:true}));"
				+ "}catch(e){if(window.console)console.warn('LESCO table check',e);}};"
				+ "setTimeout(function(){c(1);},800);setTimeout(function(){c(2);},2500);})();");
	}

	/**
	 * LESCO UI 19: a table box was empty in the browser: build the table again where the server has none, draw every box
	 * again (what F5 did), start the fill sizing and the column handles again. At most 2 times per Consolidated View;
	 * one log line tells what the server had (for finding the cause).
	 */
	private void lescoRepairTables(org.zkoss.zul.Vlayout layout, List<Object[]> builds, GridTab fillTab, Object data) {
		if (layout != consolidatedLayout || layout.getPage() == null)
			return;
		boolean bad = true;
		String browserInfo = "";
		if (data instanceof java.util.Map) {
			java.util.Map<?, ?> m = (java.util.Map<?, ?>) data;
			bad = !Boolean.FALSE.equals(m.get("bad"));
			browserInfo = "check " + m.get("check") + ", browser: " + m.get("info");
		}
		if (!bad)
			return;
		Object done = layout.getAttribute(ON_LESCO_TABLES_MISSING);
		int count = done instanceof Integer ? (Integer) done : 0;
		if (count >= 2)
			return;
		layout.setAttribute(ON_LESCO_TABLES_MISSING, count + 1);
		StringBuilder info = new StringBuilder();
		for (Object[] entry : builds) {
			Div placeholder = (Div) entry[0];
			GridTab gt = (GridTab) entry[1];
			if (!placeholder.isVisible())
				continue; // LESCO UI 26: hidden by its display logic, has no table on purpose
			boolean hadTable = !placeholder.getChildren().isEmpty();
			info.append(gt.getName()).append(": server table=").append(hadTable ? "yes" : "NO")
					.append(", attached=").append(placeholder.getPage() != null)
					.append(", rows=").append(gt.getRowCount()).append("; ");
			if (!hadTable)
				placeholder.appendChild(buildConsolidatedCustomTable(gt));
			placeholder.invalidate();
		}
		lescoLog.warning("LESCO UI 19 table box empty in browser, drawn again (try " + (count + 1) + "): " + info
				+ " | " + browserInfo);
		if (fillTab != null)
			lescoStartFillHeight(layout.getUuid());
		org.zkoss.zk.ui.util.Clients.evalJavaScript("setTimeout(function(){" + LESCO_RESIZE_HANDLES_SCRIPT + "},0);");
		lescoCheckTablesInBrowser(layout.getUuid());
	}

	/**
	 * LESCO UI 13 Fill Window Height (browser): lescoCvFill(layoutId) sets the height of the fill box
	 * (.lesco-cv-fillbox) so that all sections together are exactly as tall as the Consolidated View (no page scroll):
	 * box at 0 height, measure the lowest bottom edge of the shown sections, give the box what is left (at least 200px,
	 * then the page scrolls as before). lescoCvFillWatch(layoutId) runs it now, on browser resize and whenever another
	 * section changes size (collapse, display logic); it stops when the layout is gone (back to Tab View).
	 */
	private static final String LESCO_FILL_SCRIPT = "if(!window.lescoCvFill){"
			+ "window.lescoCvFill=function(id){var L=document.getElementById(id);if(!L)return false;"
			+ "var f=L.querySelector('.lesco-cv-fillbox');if(!f||f.offsetParent===null)return true;"
			+ "f.style.height='0px';var base=f.offsetHeight;"
			+ "var top=L.getBoundingClientRect().top+L.clientTop-L.scrollTop;var bottom=top;"
			+ "L.querySelectorAll(':scope > .z-vlayout-inner > *').forEach(function(k){"
			+ "if(k.offsetParent===null)return;var r=k.getBoundingClientRect();"
			+ "var b=r.bottom+(parseFloat(getComputedStyle(k).marginBottom)||0);if(b>bottom)bottom=b;});"
			+ "f.style.height=Math.max(200,base+L.clientHeight-(bottom-top)-2)+'px';return true;};"
			+ "window.lescoCvFillWatch=function(id){var L=document.getElementById(id);if(!L||L.lescoFill)return;"
			+ "L.lescoFill=true;var ro=null,t=null;"
			+ "var run=function(){clearTimeout(t);t=setTimeout(function(){if(!window.lescoCvFill(id)){"
			+ "window.removeEventListener('resize',run);if(ro)ro.disconnect();}},30);};"
			+ "if(window.ResizeObserver){ro=new ResizeObserver(run);ro.observe(L);"
			+ "L.querySelectorAll(':scope > .z-vlayout-inner > *').forEach(function(k){"
			+ "if(!k.classList.contains('lesco-cv-fillbox'))ro.observe(k);});}"
			+ "window.addEventListener('resize',run);run();setTimeout(run,500);};}";

	/** LESCO UI 10: attribute of a table section box (multi-row placeholder) = its GridTab, for the Jump Bar link */
	private static final String LESCO_JUMP_TAB = "lesco.jump.tab";

	/**
	 * LESCO UI 10 "Show Jump Bar": puts a bar at the top of the Consolidated View with one link per section, in page
	 * order (form sections: their title, else Tab Customization Name / tab name; table sections: Tab Customization Name /
	 * tab name). The bar stays at the top while scrolling (sticky); a click scrolls smoothly to the section, below the
	 * bar. Links of hidden sections (display logic) are hidden in the browser. All client side, no server round trip.
	 * The bar is a new component of consolidatedLayout without any "consolidated.*" attribute, so the exit / refresh
	 * code ignores it and it is dropped together with consolidatedLayout. Fewer than 2 sections = no bar.
	 */
	private void addLescoJumpBar(IADTabpanel headerTabParam) {
		List<Object[]> links = new ArrayList<>(); // {scroll target, link text}
		for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
			ADTabpanel adTab = null;
			if (Boolean.TRUE.equals(c.getAttribute("consolidated.header.div")) && headerTabParam instanceof ADTabpanel) {
				adTab = (ADTabpanel) headerTabParam;
			} else if (c.getAttribute("consolidated.form.div") instanceof Integer) {
				IADTabpanel p = getADTabpanel((Integer) c.getAttribute("consolidated.form.div"));
				if (p instanceof ADTabpanel)
					adTab = (ADTabpanel) p;
			}
			if (adTab != null) {
				org.zkoss.zk.ui.Component box = adTab.getLescoSectionBox();
				if (box == null)
					continue;
				String text = adTab.getLescoSectionTitle();
				links.add(new Object[] { box, text != null ? text : ADTabpanel.lescoSectionLinkText(adTab.getGridTab()) });
			} else if (c.getAttribute(LESCO_JUMP_TAB) instanceof GridTab) {
				links.add(new Object[] { c, ADTabpanel.lescoSectionLinkText((GridTab) c.getAttribute(LESCO_JUMP_TAB)) });
			}
		}
		if (links.size() < 2)
			return;

		Div bar = new Div();
		bar.setSclass("lesco-cv-jumpbar");
		bar.setStyle("position: sticky; top: 0; z-index: 5; background: #f4f7fb; border-bottom: 1px solid #c9d4e2; "
				+ "padding: 5px 12px; box-sizing: border-box; width: 100%;");
		consolidatedLayout.insertBefore(bar, consolidatedLayout.getFirstChild());

		org.zkoss.zul.Label goTo = new org.zkoss.zul.Label("Go to:");
		goTo.setStyle("color: #1f3b63; font-weight: 600; font-size: 12px; margin-right: 8px;");
		bar.appendChild(goTo);
		String barId = bar.getUuid();
		for (Object[] link : links) {
			org.zkoss.zk.ui.Component target = (org.zkoss.zk.ui.Component) link[0];
			org.zkoss.zul.A a = new org.zkoss.zul.A((String) link[1]);
			a.setStyle("display: inline-block; padding: 1px 10px; margin: 2px 6px 2px 0; font-size: 12px; "
					+ "color: #1f3b63 !important; background: #fff; border: 1px solid #c9d4e2; border-radius: 10px; "
					+ "text-decoration: none; cursor: pointer;");
			a.setClientAttribute("data-lesco-target", target.getUuid());
			// scroll the nearest scrolling box so the section starts just below the (sticky) bar
			a.setWidgetListener("onClick", "var t=document.getElementById('" + target.getUuid() + "');"
					+ "if(!t||t.offsetParent===null)return;"
					+ "var s=t.parentNode;"
					+ "while(s&&s!==document.body&&!(s.scrollHeight>s.clientHeight+1"
					+ "&&/(auto|scroll)/.test(getComputedStyle(s).overflowY)))s=s.parentNode;"
					+ "var b=document.getElementById('" + barId + "');var off=(b?b.offsetHeight:0)+6;"
					+ "if(s&&s!==document.body){s.scrollTo({top:s.scrollTop+t.getBoundingClientRect().top"
					+ "-s.getBoundingClientRect().top-off,behavior:'smooth'});}"
					+ "else{t.scrollIntoView({behavior:'smooth',block:'start'});}");
			bar.appendChild(a);
		}
		// hide the links of hidden sections (display logic), checked when shown and again on mouse over
		String hideHidden = "var n=this.$n();if(!n)return;"
				+ "n.querySelectorAll('[data-lesco-target]').forEach(function(a){"
				+ "var t=document.getElementById(a.getAttribute('data-lesco-target'));"
				+ "a.style.display=(!t||t.offsetParent===null)?'none':'inline-block';});";
		bar.setWidgetListener("onBind", "var w=this;setTimeout(function(){(function(){" + hideHidden + "}).call(w);},300);");
		bar.setWidgetListener("onMouseOver", hideHidden);
	}

	/** AD_SysConfig (System level or client): comma separated TABLE.COLUMN list of YesNo columns that are clickable in the Consolidated View table */
	private static final String CONSOLIDATED_EDITABLE_COLUMNS = "LESCO_CV_EDITABLE_COLUMNS";

	/**
	 * AD_SysConfig (System level or client): comma separated table names of Single Row detail tabs that the Consolidated View shows as
	 * the multi-row table (all records) instead of a form of the current record only. The form has no record navigation in the
	 * Consolidated View, so a Single Row tab with several records (e.g. MR_LF_TAB1, the customers of a Load Factor Exemption document)
	 * would show only its first record. Tab View is not affected.
	 */
	private static final String CONSOLIDATED_GRID_TABLES = "LESCO_CV_GRID_TABLES";

	/** Component attribute: a Single Row tab switched to grid presentation on Consolidated View entry (switched back on exit) */
	private static final String CONSOLIDATED_FORCED_GRID = "consolidated.forced.grid";

	/**
	 * LESCO: presentation of a detail tab in the Consolidated View.
	 * @return true = form of the current record (Single Row tab), false = multi-row table (Multi Row tab, or Single Row tab whose table
	 *         is listed in AD_SysConfig LESCO_CV_GRID_TABLES)
	 */
	public static boolean isConsolidatedFormTab(GridTab gridTab) {
		if (gridTab == null || !gridTab.isSingleRow())
			return false;
		String value = MSysConfig.getValue(CONSOLIDATED_GRID_TABLES, "", Env.getAD_Client_ID(Env.getCtx()));
		if (value == null || value.trim().length() == 0)
			return true;
		String table = gridTab.getTableName();
		for (String e : value.split(",")) {
			if (e.trim().equalsIgnoreCase(table))
				return false;
		}
		return true;
	}

	/**
	 * LESCO: read AD_SysConfig LESCO_CV_EDITABLE_COLUMNS.
	 * @return upper case TABLE.COLUMN entries; empty list when the record is missing or empty
	 */
	private List<String> getConsolidatedEditableColumns() {
		List<String> list = new ArrayList<>();
		String value = MSysConfig.getValue(CONSOLIDATED_EDITABLE_COLUMNS, "", Env.getAD_Client_ID(Env.getCtx()));
		if (value != null) {
			for (String e : value.split(",")) {
				if (e.trim().length() > 0)
					list.add(e.trim().toUpperCase());
			}
		}
		return list;
	}

	/**
	 * LESCO: true when the column is listed in LESCO_CV_EDITABLE_COLUMNS and the AD read-only logic of the field allows editing row r
	 * (same call as GridTabRowRenderer, per-row context).
	 */
	private boolean isConsolidatedEditableCell(List<String> editableColumns, GridTab gridTab, GridField field, int row) {
		if (editableColumns.isEmpty())
			return false;
		String key = (gridTab.getTableName() + "." + field.getColumnName()).toUpperCase();
		if (!editableColumns.contains(key))
			return false;
		try {
			return field.isEditable(new GridRowCtx(Env.getCtx(), gridTab, row), true, true);
		} catch (Exception e) {
			return false;
		}
	}

	/**
	 * LESCO: a checkbox of the Consolidated View table was clicked. Same steps as the real grid: make the row current, set the value
	 * through the GridTab (the data status event runs the callouts, e.g. pbl_str_QueueCheckBox, and saves as in Tab View), then redraw
	 * the snapshot from the real data. A refused navigation restores the old state.
	 */
	private void onConsolidatedCheck(GridTab gridTab, GridField field, Div wrapper, org.zkoss.zul.Checkbox checkbox, int row) {
		boolean newValue = checkbox.isChecked();
		try {
			if (gridTab.navigate(row) != row) {
				checkbox.setChecked(!newValue);
				return;
			}
			gridTab.setValue(field, Boolean.valueOf(newValue));
		} finally {
			org.zkoss.zk.ui.Component parent = wrapper.getParent();
			if (parent != null) {
				parent.getChildren().clear();
				parent.appendChild(buildConsolidatedCustomTable(gridTab));
			}
		}
	}

	/**
	 * Same width priority used by {@link GridView#applyConsolidatedColumnSizing}: a field's
	 * Custom Column Width wins if set, else its Default Column Width, else a width computed
	 * from the wider of its header's longest word or its actual sampled data.
	 */
	private int getConsolidatedCustomTableColumnWidth(GridField field, GridTab gridTab) {
		if (field.getCustomColumnWidth() > 0)
			return field.getCustomColumnWidth();
		if (field.getDefaultColumnWidth() > 0)
			return field.getDefaultColumnWidth();
		String header = field.getHeader();
		int longestHeaderWord = 0;
		if (header != null) {
			for (String word : header.trim().split("\\s+")) {
				if (word.length() > longestHeaderWord)
					longestHeaderWord = word.length();
			}
		}
		int maxValueLen = 0;
		int sampleRows = Math.min(gridTab.getRowCount(), 50);
		for (int r = 0; r < sampleRows; r++) {
			Object value = gridTab.getValue(r, field.getColumnName());
			if (value != null) {
				int len = String.valueOf(value).length();
				if (len > maxValueLen)
					maxValueLen = len;
			}
		}
		int chars = Math.max(longestHeaderWord, maxValueLen);
		return Math.max((chars + 2) * 9, 55);
	}

	/** Multi-row tabs with this many records or fewer get the grid's natural (browser-computed) height instead of the fixed 250px cap */
	// ROD (org.zkoss.zul.grid.rod=true in zk.xml) only renders an initial batch of
	// rows sized to a guessed viewport when no fixed height/scrollbar exists to
	// trigger on-scroll loading of the rest. Empirically that initial batch covers
	// at least 7 rows reliably; staying at or under that keeps natural-height mode
	// (no scrollbar) safe. Above it, fall back to a fixed scrollable height instead.
	private static final int MULTI_ROW_NATURAL_HEIGHT_LIMIT = 7;
	private static final String MULTI_ROW_FIXED_HEIGHT = "300px";

	/**
	 * @return true when the detail pane is currently in consolidated view mode
	 */
	public boolean isConsolidatedMode() {
		return consolidatedLayout != null;
	}

	/**
	 * In consolidated mode, call activate(true) on every visible IADTabpanel
	 * so they reload data when the header record changes, then rebuild every
	 * Multi Row table's HTML snapshot from the now-refreshed data.
	 */
	public void activateAllConsolidatedPanels() {
		if (consolidatedLayout == null) return;
		for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
			if (c instanceof IADTabpanel) {
				((IADTabpanel) c).activate(true);
			} else if (c.getAttribute("consolidated.form.div") instanceof Integer) {
				// Single Row Layout detail tabs (e.g. Summary Actions) are never re-parented
				// into consolidatedLayout themselves -- only their extracted form content div
				// is (see setConsolidatedMode()) -- so the direct-IADTabpanel check above never
				// finds them, and they'd otherwise never get reactivated/requeried when the
				// header record changes. Same lookup technique already used to find them on exit.
				int tabIndex = (Integer) c.getAttribute("consolidated.form.div");
				IADTabpanel detailTabPanel = getADTabpanel(tabIndex);
				if (detailTabPanel != null) {
					detailTabPanel.activate(true);
				}
			}
		}
		refreshConsolidatedMultiRowTables();
	}

	/**
	 * Rebuild every Multi Row tab's custom table snapshot from its GridTab's current data.
	 * {@link #buildConsolidatedCustomTable(GridTab)} only ever runs once, at Consolidated
	 * View entry - it's a static HTML snapshot, not a live-bound widget, so it never
	 * reflects a later requery (e.g. a header record change) unless rebuilt explicitly here.
	 * Deferred via the same echoEvent + poll-for-data pattern as the original build, so this
	 * runs after activate(true)'s posted ON_ACTIVATE_EVENT (and the requery it triggers) has
	 * had a chance to complete.
	 */
	private void refreshConsolidatedMultiRowTables() {
		if (consolidatedLayout == null) return;
		final List<Object[]> toRebuild = new ArrayList<>();
		for (org.zkoss.zk.ui.Component c : consolidatedLayout.getChildren()) {
			if (c instanceof IADTabpanel) {
				Object placeholder = c.getAttribute("consolidated.multirow.placeholder");
				if (placeholder instanceof Div) {
					toRebuild.add(new Object[]{placeholder, ((IADTabpanel) c).getGridTab()});
				}
			}
		}
		if (toRebuild.isEmpty()) return;

		// LESCO UI 26: several refreshes in one go -> the tables are drawn once (only the newest listener stays; every
		// call still sends its own event, so a lost event cannot block a later refresh)
		if (lescoPendingRebuild != null)
			consolidatedLayout.removeEventListener("onRebuildConsolidatedTables", lescoPendingRebuild);
		lescoPendingRebuild = new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				if (lescoPendingRebuild == this)
					lescoPendingRebuild = null;
				if (consolidatedLayout == null)
					return;
				consolidatedLayout.removeEventListener("onRebuildConsolidatedTables", this);
				for (Object[] entry : toRebuild) {
					Div placeholder = (Div) entry[0];
					GridTab gt = (GridTab) entry[1];
					// LESCO UI 26: the header record changed, so the display logic is checked again
					if (!lescoShowTableBox(placeholder, gt)) {
						placeholder.getChildren().clear();
						continue;
					}
					for (int attempt = 0; attempt < 20 && gt.getRowCount() == 0
							&& (!gt.isOpen()
									|| (gt.getTableModel() != null && gt.getTableModel().isLoading()));
							attempt++) {
						Thread.sleep(50);
					}
					placeholder.getChildren().clear();
					org.zkoss.zk.ui.Component rebuilt = buildConsolidatedCustomTable(gt);
					// LESCO UI 13: new data (header record changed) -> a scrolling table starts at the top again
					if (rebuilt instanceof Div)
						((Div) rebuilt).setClientAttribute("data-lesco-reset", "1");
					placeholder.appendChild(rebuilt);
					LescoTestingPage.refreshPeeks(gt.getWindowNo()); // UI plan: "2 meters" in the closed box title
				}
			}
		};
		consolidatedLayout.addEventListener("onRebuildConsolidatedTables", lescoPendingRebuild);
		Events.echoEvent("onRebuildConsolidatedTables", consolidatedLayout, null);
	}

	/** LESCO UI 26: the waiting refresh of the custom tables (null = none), see refreshConsolidatedMultiRowTables */
	private EventListener<Event> lescoPendingRebuild = null;

	/**
	 * LESCO UI 26: shows or hides the box of a table section by the display logic of its tab, as Compiere does with the tab
	 * (MR View Details: General or MDI table). Only in the windows of LESCO_CV_FAST_TABLE_WINDOWS, else always shown.
	 * @return true = shown, the table must be built
	 */
	private static boolean lescoShowTableBox(Div placeholder, GridTab gt) {
		boolean shown = !ADTabpanel.isLescoFastTableWindow(gt.getAD_Window_ID()) || gt.isDisplayed()
				|| LescoTestingPage.tabTitle(gt) != null; // LESCO testing page: all fields are always shown
		if (placeholder.isVisible() != shown)
			placeholder.setVisible(shown);
		return shown;
	}

	/**
	 * Get selected tab index
	 * @return selected tab index
	 */
	public int getSelectedIndex() {
		return tabbox.getSelectedIndex();
	}

	/**
	 * Set selected tab index
	 * @param curTabIndex
	 */
	public void setSelectedIndex(int curTabIndex) {
		tabbox.setSelectedIndex(curTabIndex);
		prevSelectedIndex = curTabIndex;
	}

	/**
	 * Get number of tabs
	 * @return number of tabs
	 */
	public int getTabcount() {
		int count = 0;
		Tabs tabs = tabbox.getTabs();
		if (tabs != null)
			count = tabs.getChildren().size();
		return count;
	}

	/**
	 * Undo last tab selection
	 */
	public void undoLastTabSelection() {
		tabbox.setSelectedIndex(prevSelectedIndex);
	}

	/**
	 * Redraw tabbox
	 */
	public void refresh() {
		tabbox.invalidate();
	}

	/**
	 * Replace or add IADTabpanel to tabbox.
	 * @param index
	 * @param tabPanel
	 * @param tabLabel
	 */
	public void setADTabpanel(int index, IADTabpanel tabPanel, ADTabLabel tabLabel) {
		if (index < getTabcount()) {
			tabbox.getTabpanel(index).appendChild(tabPanel);
		} else {
			addADTabpanel(tabPanel, tabLabel);
		}
	}

	/**
	 * Replace or add IADTabpanel to tabbox.
	 * @param index
	 * @param tabPanel
	 * @param tabLabel
	 * @param enabled
	 */
	public void setADTabpanel(int index, IADTabpanel tabPanel, ADTabLabel tabLabel, boolean enabled) {
		if (index < getTabcount()) {
			tabbox.getTabpanel(index).appendChild(tabPanel);
		} else {
			addADTabpanel(tabPanel, tabLabel, enabled);
		}
	}

	/**
	 * Add IADTabpanel to tabbox
	 * @param tabPanel
	 * @param tabLabel
	 */
	public void addADTabpanel(IADTabpanel tabPanel, ADTabLabel tabLabel) {
		addADTabpanel(tabPanel, tabLabel, true);
	}

	/**
	 * Add IADTabpanel to tabbox
	 * @param tabPanel
	 * @param tabLabel
	 * @param enabled
	 */
	public void addADTabpanel(IADTabpanel tabPanel, ADTabLabel tabLabel, boolean enabled) {
		Tabs tabs = tabbox.getTabs();
		if (tabs == null) {
			tabs = new Tabs();
			tabbox.appendChild(tabs);
		}
		Tab tab = new Tab();
		tabs.appendChild(tab);
		tab.setLabel(tabLabel.label);
		if (!enabled) {
			tab.setDisabled(true);
			tab.setSclass("adwindow-detailpane-sub-tab");
		}

		tab.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				//click on tab title trigger edit of current row
				Tab tab = (Tab) event.getTarget();
				if (!tab.isSelected())
					return;

				if (Executions.getCurrent().getAttribute(TABBOX_ONSELECT_ATTRIBUTE) != null)
					return;

				org.zkoss.zul.Tabpanel zkTabpanel = tab.getLinkedPanel();
				IADTabpanel adtab = null;
				for(Component c : zkTabpanel.getChildren()) {
					if (c instanceof IADTabpanel) {
						adtab = (IADTabpanel) c;
						break;
					}
				}
				if (adtab != null && adtab.isDetailPaneMode()) {
					onEdit(adtab.getGridTab().isSingleRow());
				}
			}
		});

		Tabpanels tabpanels = tabbox.getTabpanels();
		if (tabpanels == null) {
			tabpanels = new Tabpanels();
			ZKUpdateUtil.setWidth(tabpanels, "100%");
			tabbox.appendChild(tabpanels);
		}
		Tabpanel tp = new Tabpanel();
		tabpanels.appendChild(tp);

		//setup toolbar
		ToolBar toolbar = tp.getToolbar();
		HashMap<String, ToolBarButton> buttons = new HashMap<String, ToolBarButton>();
		ToolBarButton button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.NEW));
		else
			button.setImage(ThemeManager.getThemeResource(NEW_IMAGE));
		button.setId(BTN_NEW_ID);
		button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				if (event.getTarget().isVisible())
					onNew();
			}
		});
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "SaveCreate")) + "    Shift+Alt+N");
		buttons.put(BTN_NEW_ID.substring(3, BTN_NEW_ID.length()), button);

		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.EDIT));
		else
			button.setImage(ThemeManager.getThemeResource(EDIT_IMAGE));
		button.setId(BTN_EDIT_ID);
		button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				if (event.getTarget().isVisible())
					onEdit(true);
			}
		});
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "EditRecord")) + "    Shift+Alt+E");
		buttons.put(BTN_EDIT_ID.substring(3, BTN_EDIT_ID.length()), button);

		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.DELETE));
		else
			button.setImage(ThemeManager.getThemeResource(DELETE_IMAGE));
		button.setId(BTN_DELETE_ID);
		button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				if (event.getTarget().isVisible()) {
					Event openEvent = new Event(ON_DELETE_EVENT, DetailPane.this);
					eventListener.onEvent(openEvent);
				}
			}
		});
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Delete")) + "    Shift+Alt+D");
		buttons.put(BTN_DELETE_ID.substring(3, BTN_DELETE_ID.length()), button);

		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.SAVE));
		else
			button.setImage(ThemeManager.getThemeResource(SAVE_IMAGE));
		button.setId(BTN_SAVE_ID);
		button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				if (event.getTarget().isVisible()) {
					Event openEvent = new Event(ON_SAVE_EVENT, DetailPane.this);
					eventListener.onEvent(openEvent);
				}
			}
		});
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Save")) + "    Shift+Alt+S");
		buttons.put(BTN_SAVE_ID.substring(3, BTN_SAVE_ID.length()), button);

		if (!tabPanel.getGridTab().isSortTab()) {
			button = new ToolBarButton();
			if (ThemeManager.isUseFontIconForImage())
				button.setIconSclass(Icon.getIconSclass(Icon.PROCESS));
			else
				button.setImage(ThemeManager.getThemeResource(PROCESS_IMAGE));
			button.setId(BTN_PROCESS_ID);
			button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
				@Override
				public void onEvent(Event event) throws Exception {
					if (event.getTarget().isVisible())
						onProcess(event.getTarget());
				}
			});
			button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Process")) + "    Shift+Alt+O");
			buttons.put(BTN_PROCESS_ID.substring(3, BTN_PROCESS_ID.length()), button);
		}

		// ADD Quick Form Button
		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.QUICK_FORM));
		else
			button.setImage(ThemeManager.getThemeResource(QUICK_FORM_IMAGE));
		button.setId(BTN_QUICK_FORM_ID);
		button.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception
			{
				if (event.getTarget().isVisible()) {
					Event openEvent = new Event(ON_QUICK_FORM_EVENT, DetailPane.this);
					eventListener.onEvent(openEvent);
				}
			}
		});
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "QuickForm")) + "    Shift+Alt+F");
		buttons.put(BTN_QUICK_FORM_ID.substring(3, BTN_QUICK_FORM_ID.length()), button);

		// ADD Customize grid button
		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.CUSTOMIZE));
		else
			button.setImage(ThemeManager.getThemeResource(CUSTOMIZE_IMAGE));
		button.setId(BTN_CUSTOMIZE_ID);
		button.addEventListener(Events.ON_CLICK, e -> { if(e.getTarget().isVisible()) onCustomize(e); });
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Customize")));
		buttons.put(BTN_CUSTOMIZE_ID.substring(3, BTN_CUSTOMIZE_ID.length()), button);

		// ADD toggle grid button
		button = new ToolBarButton();
		if (ThemeManager.isUseFontIconForImage())
			button.setIconSclass(Icon.getIconSclass(Icon.MULTI));
		else
			button.setImage(ThemeManager.getThemeResource(TOGGLE_IMAGE));
		button.setId(BTN_TOGGLE_ID);
		button.addEventListener(Events.ON_CLICK, e -> { if(e.getTarget().isVisible()) onToggle(e); });
		button.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Toggle")) + "    Shift+Alt+T");
		buttons.put(BTN_TOGGLE_ID.substring(3, BTN_TOGGLE_ID.length()), button);

		//Detail toolbar button configure at AD_ToolBarButton
		MToolBarButton[] officialButtons = MToolBarButton.getToolbarButtons("D", null);
		for (MToolBarButton toolbarButton : officialButtons) {
			if ( !toolbarButton.isActive() ) {
				buttons.remove(toolbarButton.getComponentName());
			} else {
				if ( toolbarButton.isCustomization() ) {
					String actionId = toolbarButton.getActionClassName();
					IServiceHolder<IAction> serviceHolder = Actions.getAction(actionId);
					if ( serviceHolder != null && serviceHolder.getService() != null ) {

						String labelKey = actionId + ".label";
						String tooltipKey = actionId + ".tooltip";
						String label = Msg.getMsg(Env.getCtx(), labelKey, true);
						String tooltiptext = Msg.getMsg(Env.getCtx(), labelKey, false);
						if (Util.isEmpty(tooltiptext, true))
							tooltiptext = Msg.getMsg(Env.getCtx(), tooltipKey, true);
						if ( labelKey.equals(label) ) {
							label = toolbarButton.getName();
						}
						if ( tooltipKey.equals(tooltiptext) || labelKey.equals(tooltiptext)) {
							tooltiptext = label;
						}
						ToolBarButton btn = new ToolBarButton();
						btn.setName("Btn"+toolbarButton.getComponentName());
						btn.setId("Btn"+toolbarButton.getComponentName());
						btn.setTooltiptext(tooltiptext);
						btn.setDisabled(false);
						btn.setIconSclass(null);
						if (ThemeManager.isUseFontIconForImage()) {
							String iconSclass = Actions.getActionIconSclass(actionId);
							if (!Util.isEmpty(iconSclass, true)) {
								btn.setIconSclass(iconSclass);
								LayoutUtils.addSclass("font-icon-toolbar-button", btn);
							}
						}
						//not using font icon, fallback to image or label
						if (Util.isEmpty(btn.getIconSclass(), true)) {
							AImage aImage = Actions.getActionImage(actionId);
							if ( aImage != null ) {
								btn.setImageContent(aImage);
							} else {
								btn.setLabel(label);
							}
						}

						ToolbarCustomButton toolbarCustomBtn = new ToolbarCustomButton(toolbarButton, btn, actionId, tabPanel.getGridTab().getWindowNo(), tabPanel.getGridTab().getTabNo());
						tp.toolbarCustomButtons.put(btn, toolbarCustomBtn);

						toolbar.appendChild(btn);
					}
				} else {
					if (buttons.get(toolbarButton.getComponentName()) != null) {
						toolbar.appendChild(buttons.get(toolbarButton.getComponentName()));
						if (toolbarButton.isAddSeparator()) {
							toolbar.appendChild(new Separator("vertical"));
						}
					}
				}
			}
		}

		//container for status and error text
		FlexHlayout messageContainer = new FlexHlayout();
		messageContainer.setPack(FlexHlayout.PackType.END);
		messageContainer.setAlign(FlexHlayout.AlignType.CENTER);
		messageContainer.setSclass("adwindow-detailpane-message");
		messageContainer.setId("messages");
		if (ClientInfo.minWidth(ClientInfo.SMALL_WIDTH))
			toolbar.appendChild(new Space());
		toolbar.appendChild(messageContainer);
		toolbar.setSclass("adwindow-detailpane-toolbar");
		ZKUpdateUtil.setVflex(toolbar, "0");
		messageContainers.put(tabLabel.AD_Tab_ID, messageContainer);
		tabPanel.setAttribute("AD_Tab_ID", tabLabel.AD_Tab_ID);

		if (ClientInfo.isMobile() && ClientInfo.maxWidth(ClientInfo.SMALL_WIDTH)) {
			tp.createOverflowButton();
		}

		RecordToolbar recordToolbar = new RecordToolbar(tabPanel.getGridTab());
		recordToolbar.addEventListener(ON_RECORD_NAVIGATE_EVENT, eventListener);
		tp.setRecordToolbar(recordToolbar);
		tp.setADTabpanel(tabPanel);
		if (tabPanel instanceof ADTabpanel adTabpanel) {
			tp.addEventListener(ADTabpanel.ON_SWIPE_RIGHT, e -> {
				RecordToolbar rtb = tp.getRecordToolbar();
				if (rtb != null && rtb.isVisible()) {
					if (!rtb.btnPrevious.isDisabled()) {
						LayoutUtils.addSclass(ADTabpanel.SLIDE_RIGHT_OUT_CSS, adTabpanel.form);
						Events.sendEvent(Events.ON_CLICK, rtb.btnPrevious, null);
					}
				}
			});
			tp.addEventListener(ADTabpanel.ON_SWIPE_LEFT, e -> {
				RecordToolbar rtb = tp.getRecordToolbar();
				if (rtb != null && rtb.isVisible()) {
					if (!rtb.btnNext.isDisabled()) {
						LayoutUtils.addSclass(ADTabpanel.SLIDE_LEFT_OUT_CSS, adTabpanel.form);
						Events.sendEvent(Events.ON_CLICK, rtb.btnNext, null);
					}
				}
			});
			adTabpanel.setupFormSwipeListener(tp);
		}

		if (tabPanel.getGridView() != null) {
			tabPanel.addEventListener(ADTabpanel.ON_DYNAMIC_DISPLAY_EVENT, this);
			tabPanel.getGridView().addEventListener(ON_EDIT_EVENT, new EventListener<Event>() {
				@Override
				public void onEvent(Event event) throws Exception {
					GridView gridView = (GridView) event.getTarget();
					if (gridView.isDetailPaneMode())
						onEdit(true);
				}
			});
		}
	}

	/**
	 * Toggle between grid and form view
	 * @param e
	 */
	protected void onToggle(Event e) {
		var adTabPanel = getSelectedADTabpanel();
		if(!(adTabPanel instanceof ADSortTab)) {
			adTabPanel.switchRowPresentation();

			ToolBarButton btnCustomize = getSelectedPanel().getToolbarButton(BTN_CUSTOMIZE_ID);
			if (btnCustomize != null)
				btnCustomize.setDisabled(!adTabPanel.isGridView());

			Tabpanel tabPanel = (Tabpanel) tabbox.getSelectedTabpanel();
			tabPanel.setToggleToFormView(!adTabPanel.isGridView());
			tabPanel.afterToggle();

			if (adTabPanel != null && adTabPanel instanceof HtmlBasedComponent) {
				((HtmlBasedComponent)adTabPanel).focus();
			}
		}
	}

	/**
	 * Open customize grid view dialog.
	 * @param e
	 */
	protected void onCustomize(Event e) {
		if (getSelectedADTabpanel() instanceof ADTabpanel) {
			ADTabpanel tabPanel = (ADTabpanel) getSelectedADTabpanel();
			CustomizeGridViewDialog.onCustomize(tabPanel, b -> {
				ADWindow adwindow = ADWindow.findADWindow(DetailPane.this);
				if (adwindow != null)
					adwindow.getADWindowContent().focusToLastFocusEditor();
			});
		}
	}

	/**
	 * Open process list popup
	 * @param button
	 */
	protected void onProcess(Component button) {
		ProcessButtonPopup popup = new ProcessButtonPopup();
		IADTabpanel adtab = getSelectedADTabpanel();
		if (adtab.getToolbarButtons() != null && adtab.getToolbarButtons().size() > 0)
			popup.render(adtab.getToolbarButtons());
		if (popup.getChildren().size() > 0) {
			popup.setPage(button.getPage());
			popup.open(button, "after_start");
		}
	}

	/**
	 * Set event listener for DetailPane events
	 * @param listener
	 */
	public void setEventListener(EventListener<Event> listener) {
		eventListener = listener;
	}

	/**
	 * Remove all tabs and tabpanels
	 */
	public void reset() {
		if (tabbox.getTabs() != null) {
			tabbox.getTabs().getChildren().clear();
		}
		if (tabbox.getTabpanels() != null) {
			tabbox.getTabpanels().getChildren().clear();
		}

	}

	/**
	 * Get IADTabpanel at index
	 * @param index
	 * @return IADTabpanel at index
	 */
	public IADTabpanel getADTabpanel(int index) {
		if (index < 0 || index >= tabbox.getTabpanels().getChildren().size())
			return null;

		org.zkoss.zul.Tabpanel tabPanel = tabbox.getTabpanel(index);
		for(Component c : tabPanel.getChildren()) {
			if (c instanceof IADTabpanel)
				return (IADTabpanel)c;
		}
		return null;
	}

	/**
	 * Get IADTabpanel for selected tab
	 * @return selected IADTabpanel
	 */
	public IADTabpanel getSelectedADTabpanel() {
		org.zkoss.zul.Tabpanel selectedPanel = tabbox.getSelectedPanel();
		if (selectedPanel != null) {
			for(Component c : selectedPanel.getChildren()) {
				if (c instanceof IADTabpanel)
					return (IADTabpanel)c;
			}
		}
		return null;
	}

	/**
	 * Get tab panel of selected tab
	 * @return selected {@link Tabpanel}
	 */
	public Tabpanel getSelectedPanel() {
		return (Tabpanel) tabbox.getSelectedPanel();
	}

	/**
	 * Set status and error text for selected tab.
	 * @param status
	 * @param error
	 */
	public void setStatusMessage(String status, boolean error) {
		IADTabpanel tabPanel = getSelectedADTabpanel();
		if (tabPanel == null) return;
		FlexHlayout messageContainer = messageContainers.get(tabPanel.getAttribute("AD_Tab_ID"));

		Execution execution = Executions.getCurrent();
		if (execution != null) {
			String key = this.getClass().getName()+"."+messageContainer.getUuid();
			Object o = execution.getAttribute(key);
			if (o != null) {
				if (status == null || status.trim().length() == 0)
					return;
			} else {
				execution.setAttribute(key, Boolean.TRUE);
			}
		}

		messageContainer.getChildren().clear();
		//store in attribute for retrieval in ON_CLICK event
		messageContainer.setAttribute(STATUS_ERROR_ATTRIBUTE, error);
		messageContainer.setAttribute(STATUS_TEXT_ATTRIBUTE, status);
		messageContainer.setSclass(error ? "docstatus-error" : "docstatus-normal");

		if (status == null || status.trim().length() == 0)
			return;

		String labelText = buildLabelText(status);
		if (error) {
			Component ref = isCollapsed(this) ? findTabpanel(this) : findTabpanel(messageContainer);
			Clients.showNotification(buildNotificationText(status), "error", ref, "top_left", 3500, true);
		}
		Label label = new Label(labelText);
		messageContainer.appendChild(label);
		if (labelText.length() != status.length()) {
			label.addEventListener(Events.ON_CLICK, this);
			label.setStyle("cursor: pointer");

			label = new Label(" ...");
			label.setStyle("cursor: pointer");
			messageContainer.appendChild(label);
			label.addEventListener(Events.ON_CLICK, this);
		} else if (ClientInfo.maxWidth(ClientInfo.SMALL_WIDTH)) {
			label.addEventListener(Events.ON_CLICK, this);
			label.setStyle("cursor: pointer");
		}

		messageContainer.appendChild(new Space());

		if (!tabPanel.isGridView()) {
			Tabpanel tp = (Tabpanel) tabbox.getSelectedTabpanel();
			if (tp.getRecordToolbar() != null) {
				tp.getRecordToolbar().dynamicDisplay();
			}
		}
	}

	/**
	 * Is parent of detailPane in collapsed state
	 * @param detailPane
	 * @return true if parent of detailPane is in collapsed state
	 */
	private boolean isCollapsed(DetailPane detailPane) {
		Component parent = detailPane.getParent();
		while (parent != null) {
			if (parent instanceof LayoutRegion lr)
				return !lr.isOpen();
			parent = parent.getParent();
		}
		return false;
	}

	/**
	 * Shorten status text to a more presentable length.
	 * @param statusText
	 * @return shorten status text
	 */
	private String buildLabelText(String statusText) {
		if (statusText == null)
			return "";
		if (statusText.length() <= 80)
			return statusText;

		int index = statusText.indexOf(" - java.lang.Exception");
		if (index > 0)
			return statusText.substring(0, index);
		return statusText.substring(0, 80);
	}

	/**
	 * Shorten notification text to a more presentable length.
	 * @param statusText
	 * @return shorten notification text
	 */
	private String buildNotificationText(String statusText) {
		if (statusText == null)
			return "";
		if (statusText.length() <= 140)
			return statusText;

		int index = statusText.indexOf(" - java.lang.Exception");
		if (index > 0)
			return statusText.substring(0, index);
		return statusText.substring(0, 136) + " ...";
	}

	@Override
	public void onEvent(Event event) throws Exception {
		if (event.getName().equals(Events.ON_CLICK)) {
			Component messageContainer = event.getTarget().getParent();
			Boolean error = (Boolean) messageContainer.getAttribute(STATUS_ERROR_ATTRIBUTE);
			String status = (String) messageContainer.getAttribute(STATUS_TEXT_ATTRIBUTE);

			showPopup(error, status);
		} else if (event.getName().equals(ADTabpanel.ON_DYNAMIC_DISPLAY_EVENT)) {
			if (LayoutUtils.isReallyVisible(this))
				updateProcessToolbar();
		} else if (event.getName().equals(LayoutUtils.ON_REDRAW_EVENT)) {
			ExecutionCtrl ctrl = (ExecutionCtrl) Executions.getCurrent();
			Event evt = ctrl.getNextEvent();
			if (evt != null) {
				Events.sendEvent(evt);
				Events.postEvent(new Event(LayoutUtils.ON_REDRAW_EVENT, this));
				return;
			}
			LayoutUtils.redraw(this);
		} else if (event.getName().equals(Events.ON_CTRL_KEY)) {
			KeyEvent keyEvent = (KeyEvent) event;
			if (LayoutUtils.isReallyVisible(this))
				this.onCtrlKeyEvent(keyEvent);
		}
	}

	/**
	 * Create popup content for message popup window
	 * @param status
	 */
	protected void createPopupContent(String status) {
		Text t = new Text(status);
		msgPopupCnt.getChildren().clear();
		msgPopupCnt.appendChild(t);
	}

	/**
	 * Show notification popup using Clients.showNotification
	 * @param error
	 * @param msg
	 */
	private void showPopup(boolean error, String msg) {
		Clients.showNotification(buildNotificationText(msg), "error", null, "at_pointer", 3500, true);
	}

	/**
	 * Create message popup window
	 */
	private void createPopup() {
		msgPopupCnt = new Div();
		ZKUpdateUtil.setVflex(msgPopupCnt, "1");

		msgPopup = new Window();
		msgPopup.setVisible(false);
		msgPopup.setBorder(true);
		msgPopup.setClosable(true);
		msgPopup.setSizable(true);
		msgPopup.setContentStyle("overflow: auto");
		ZKUpdateUtil.setWidth(msgPopup, "500px");
		msgPopup.appendChild(msgPopupCnt);
		msgPopup.setPage(SessionManager.getAppDesktop().getComponent().getPage());
		msgPopup.setShadow(true);
	}

	@Override
	public void onPageDetached(Page page) {
		super.onPageDetached(page);
		if (msgPopup != null)
			msgPopup.detach();
		try {
			SessionManager.getSessionApplication().getKeylistener().removeEventListener(Events.ON_CTRL_KEY, this);
		} catch (Exception e){}
	}

	@Override
	public void onPageAttached(Page newpage, Page oldpage) {
		super.onPageAttached(newpage, oldpage);
		if (newpage != null) {
			SessionManager.getSessionApplication().getKeylistener().addEventListener(Events.ON_CTRL_KEY, this);
		}
	}

	/* (non-Javadoc)
	 * @see org.zkoss.zk.ui.HtmlBasedComponent#setVflex(java.lang.String)
	 */
	@Override
	public void setVflex(String flex) {
		if (getHeight() != null)
			setHeight(null);
		super.setVflex(flex);
		ZKUpdateUtil.setVflex(tabbox, flex);
	}

	/**
	 * Update toolbar button state
	 * @param changed
	 * @param readOnly
	 */
	public void updateToolbar(boolean changed, boolean readOnly) {
		int index = getSelectedIndex();
		if (index < 0 || index >= getTabcount()) return;

		Tabpanel tabpanel = (Tabpanel) tabbox.getTabpanel(index);
		Toolbar toolbar = tabpanel.getToolbar();

		IADTabpanel adtab = getADTabpanel(index);
		if (adtab == null)
			return;
		if (adtab.getGridTab().isSortTab() || adtab.getGridTab().isReadOnly())
			readOnly = true;

		boolean insertRecord = !readOnly;
		boolean deleteRecord = !readOnly;

		if (insertRecord)
		{
			insertRecord = adtab.getGridTab().isInsertRecord();
		}
		boolean enableNew = insertRecord && !adtab.getGridTab().isSortTab();
		if (deleteRecord)
		{
			deleteRecord = adtab.getGridTab().isDeleteRecord();
		}
		boolean enableDelete = !changed && deleteRecord && !adtab.getGridTab().isSortTab() && !adtab.getGridTab().isProcessed();
		boolean enableCustomize = !adtab.getGridTab().isSortTab() && adtab.isGridView();

		ADWindow adwindow = ADWindow.findADWindow(this);
		if (adwindow == null)
			return;
		List<String> tabRestrictList = adwindow.getTabToolbarRestrictList(adtab.getGridTab().getAD_Tab_ID());
		List<String> windowRestrictList = adwindow.getWindowToolbarRestrictList();

		for(Component c : toolbar.getChildren()) {
			if (c instanceof ToolBarButton) {
				ToolBarButton btn = (ToolBarButton) c;
				if (BTN_NEW_ID.equals(btn.getId())) {
					btn.setDisabled(!enableNew);
				} else if (BTN_DELETE_ID.equals(btn.getId())) {
					btn.setDisabled(!enableDelete);
				} else if (BTN_EDIT_ID.equals(btn.getId())) {
					btn.setDisabled(false);
				} else if (BTN_SAVE_ID.equals(btn.getId())) {
					btn.setDisabled(!adtab.needSave(true, false));
				} else if (BTN_CUSTOMIZE_ID.equals(btn.getId())) {
					btn.setDisabled(!enableCustomize);
				} else if (BTN_QUICK_FORM_ID.equals(btn.getId())) {
					btn.setDisabled(!(adtab.isEnableQuickFormButton() && !adtab.getGridTab().isReadOnly()));
				} else if (BTN_TOGGLE_ID.equals(btn.getId())) {
					btn.setDisabled(adtab.getGridTab().isSortTab());
				}
				else if (tabpanel.toolbarCustomButtons.containsKey(btn))
				{
					tabpanel.toolbarCustomButtons.get(btn).updateToolbarCustomBtn(adtab, changed, readOnly);
				}

				if (windowRestrictList.contains(btn.getId())) {
					btn.setVisible(false);
				} else if (tabRestrictList.contains(btn.getId())) {
					btn.setVisible(false);
				} else if (tabpanel.toolbarCustomButtons.containsKey(btn)) {
					ToolbarCustomButton customButton = tabpanel.toolbarCustomButtons.get(btn);
					customButton.dynamicDisplay();
				}else {
					btn.setVisible(true);
				}
			}
		}

		//Not use by ADTabpanel, for custom IADTabpanel implementation.
		adtab.updateDetailToolbar(toolbar);
	}

	/**
	 * Update state of Process toolbar button.
	 */
	private void updateProcessToolbar() {
		int index = getSelectedIndex();
		if (index < 0 || index >= getTabcount()) return;

		Tabpanel tabpanel = (Tabpanel) tabbox.getTabpanel(index);
		Toolbar toolbar = tabpanel.getToolbar();

		IADTabpanel adtab = getADTabpanel(index);
		if (adtab == null) return;

		for(Component c : toolbar.getChildren()) {
			if (c instanceof ToolBarButton) {
				ToolBarButton btn = (ToolBarButton) c;
				if (BTN_PROCESS_ID.equals(btn.getId())) {
					if (adtab.getGridTab().isSortTab()) {
						btn.setDisabled(true);
					} else {
						boolean isToolbarDisabled = (adtab.getToolbarButtons() == null || adtab.getToolbarButtons().isEmpty());
						btn.setDisabled(isToolbarDisabled);
					}
					break;
				}
			}
		}
	}

	/**
	 * Edit current record of selected tab.<br/>
	 * This event will make the selected tab becomes the new header tab, i.e become the selected tab of {@link CompositeADTabbox}.
	 * @param formView true to force form view.
	 * @throws Exception
	 */
	public void onEdit(boolean formView) throws Exception {
		Event openEvent = new Event(ON_EDIT_EVENT, DetailPane.this, Boolean.valueOf(formView));
		eventListener.onEvent(openEvent);
	}

	/**
	 * Fire ON_ACTIVATE_DETAIL_EVENT for selected tab.
	 */
	public void fireActivateDetailEvent() {
		int index = tabbox.getSelectedIndex();
		IADTabpanel tabPanel = (IADTabpanel) tabbox.getTabpanel(index).getChildren().get(1);
		Event activateEvent = new Event(ON_ACTIVATE_DETAIL_EVENT, tabPanel, prevSelectedIndex);
		Events.sendEvent(activateEvent);
	}

	/**
	 * Set visibility of tab at tabIndex
	 * @param tabIndex
	 * @param visible
	 */
	public void setTabVisibility(int tabIndex, boolean visible) {
		if (tabIndex < 0 || tabbox.getTabs() == null || tabIndex >= tabbox.getTabs().getChildren().size())
			return;

		Tab tab = (Tab) tabbox.getTabs().getChildren().get(tabIndex);
		tab.setVisible(visible);
		if (tab.isSelected()) {
			tab.setSelected(false);
		}
		if (tab.getLinkedPanel() != null) {
			tab.getLinkedPanel().setVisible(visible);
		}
	}

	/**
	 * Is tab at tabIndex visible
	 * @param tabIndex
	 * @return true if tab at tabIndex is visible
	 */
	public boolean isTabVisible(int tabIndex) {
		if (tabIndex < 0 || tabbox.getTabs() == null || tabIndex >= tabbox.getTabs().getChildren().size())
			return false;

		return tabbox.getTabs().getChildren().get(tabIndex).isVisible();
	}

	/**
	 * Is tab at tabIndex enable
	 * @param tabIndex
	 * @return true if tab at tabIndex is enable
	 */
	public boolean isTabEnabled(int tabIndex) {
		if (tabIndex < 0 || tabbox.getTabs() == null || tabIndex >= tabbox.getTabs().getChildren().size())
			return false;

		Tab tab = (Tab) tabbox.getTabs().getChildren().get(tabIndex);
		return !tab.isDisabled();
	}

	/**
	 * Enable/disable tab at tabIndex
	 * @param tabIndex
	 * @param enabled
	 */
	public void setTabEnabled(int tabIndex, boolean enabled) {
		if (tabIndex < 0 || tabbox.getTabs() == null || tabIndex >= tabbox.getTabs().getChildren().size())
			return;

		Tab tab = (Tab) tabbox.getTabs().getChildren().get(tabIndex);
		tab.setDisabled(!enabled);
	}

	/**
	 * Disable all toolbar buttons
	 */
	public void disableToolbar() {
		int index = getSelectedIndex();
		if (index < 0 || index >= getTabcount()) return;

		Tabpanel tabpanel = (Tabpanel) tabbox.getTabpanel(index);
		Toolbar toolbar = tabpanel.getToolbar();
		for(Component c : toolbar.getChildren()) {
			if (c instanceof ToolBarButton) {
				ToolBarButton btn = (ToolBarButton) c;
				btn.setDisabled(true);
			}
		}
	}

	/**
	 * Find first {@link Tabpanel} that own comp.
	 * @param comp
	 * @return {@link Component}
	 */
	private Component findTabpanel(Component comp) {
		Component parent = comp.getParent();
		while (parent != null) {
			if (parent instanceof org.adempiere.webui.component.Tabpanel)
				return parent;

			parent = parent.getParent();
		}
		return null;
	}

	/**
	 * Add new row
	 * @throws Exception
	 */
	public void onNew() throws Exception {
		Event openEvent = new Event(ON_NEW_EVENT, DetailPane.this);
		eventListener.onEvent(openEvent);
	}

	/**
	 * Handle shortcut key event
	 * @param keyEvent
	 */
	private void onCtrlKeyEvent(KeyEvent keyEvent) {
		ToolBarButton btn = null;
		if (keyEvent.isAltKey() && !keyEvent.isCtrlKey() && keyEvent.isShiftKey()) { // Shift+Alt key
			if (keyEvent.getKeyCode() == ADWindowToolbar.VK_N) { // Shift+Alt+N
				btn = getSelectedPanel().getToolbarButton(BTN_NEW_ID);
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_T) {
				btn = getSelectedPanel().getToolbarButton(BTN_TOGGLE_ID);
			} else if (keyEvent.getKeyCode() == KeyEvent.HOME) {
				btn = getSelectedPanel().getRecordToolbar().btnFirst;
			} else if (keyEvent.getKeyCode() == KeyEvent.END) {
				btn = getSelectedPanel().getRecordToolbar().btnLast;
			} else if (keyEvent.getKeyCode() == KeyEvent.LEFT) {
				btn = getSelectedPanel().getRecordToolbar().btnPrevious;
			} else if (keyEvent.getKeyCode() == KeyEvent.RIGHT) {
				btn = getSelectedPanel().getRecordToolbar().btnNext;
			} else if (keyEvent.getKeyCode() == KeyEvent.HOME) {
				btn = getSelectedPanel().getRecordToolbar().btnFirst;
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_E) {
				btn = getSelectedPanel().getToolbarButton(BTN_EDIT_ID);
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_S) {
				btn = getSelectedPanel().getToolbarButton(BTN_SAVE_ID);
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_D) {
				btn = getSelectedPanel().getToolbarButton(BTN_DELETE_ID);
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_O) {
				btn = getSelectedPanel().getToolbarButton(BTN_PROCESS_ID);
			} else if (keyEvent.getKeyCode() == ADWindowToolbar.VK_F) {
				btn = getSelectedPanel().getToolbarButton(BTN_QUICK_FORM_ID);
			}
		}
		if (btn != null) {
			keyEvent.stopPropagation();
			if (!btn.isDisabled() && btn.isVisible()) {
				Events.sendEvent(btn, new Event(Events.ON_CLICK, btn));
				//client side script to close combobox popup
				String script = "(function(){let w=zk.Widget.$('#" + btn.getUuid()+"'); " +
						"zWatch.fire('onFloatUp', w);})()";
				Clients.response(new AuScript(script));
			}
		}
	}

	/**
	 * Custom {@link org.adempiere.webui.component.Tabpanel} implementation for DetailPane.
	 */
	public static class Tabpanel extends org.adempiere.webui.component.Tabpanel {
		/**
		 * generated serial id
		 */
		private static final long serialVersionUID = -2502140440194514450L;

		private ToolBar toolbar;

		private RecordToolbar recordToolBar;

		private Div pagingControl;

		private boolean toggleToFormView = false;

		private IADTabpanel adTabPanel;

		private HashMap<ToolBarButton, ToolbarCustomButton> toolbarCustomButtons = new HashMap<ToolBarButton, ToolbarCustomButton>();

		private A overflowButton;

		private Popup overflowPopup;

		public Tabpanel() {
			setSclass("adwindow-detailpane-tabpanel");
			toolbar = new ToolBar();
			appendChild(toolbar);
		}

		/**
		 * Update toolbar state after toggle between grid and form view
		 */
		public void afterToggle() {
			if (getPagingControl() != null)
				getPagingControl().setVisible(!toggleToFormView);
			if (getRecordToolbar() != null) {
				getRecordToolbar().setVisible(toggleToFormView);
				if (getRecordToolbar().isVisible())
					getRecordToolbar().dynamicDisplay();
			}
			boolean enableCustomize = !adTabPanel.getGridTab().isSortTab() && adTabPanel.isGridView();

			Optional<ToolBarButton> optional = getToolbarButtons().stream().filter(e -> BTN_CUSTOMIZE_ID.equals(e.getId())).findFirst();
			if (optional.isPresent())
				optional.get().setDisabled(!enableCustomize);
		}

		/**
		 * Set form view state of selected tab
		 * @param b
		 */
		public void setToggleToFormView(boolean b) {
			toggleToFormView  = b;
		}

		/**
		 * Is selected tab in form view
		 * @return true if tab have been toggle to form view
		 */
		public boolean isToggleToFormView() {
			return toggleToFormView;
		}

		/**
		 *
		 * @param tabPanel
		 */
		public void setADTabpanel(IADTabpanel tabPanel) {
			appendChild(tabPanel);
			this.adTabPanel = tabPanel;
			if (tabPanel instanceof ADTabpanel) {
				tabPanel.addEventListener(ADTabpanel.ON_SWITCH_VIEW_EVENT, e -> {
					if (recordToolBar != null && tabPanel.isGridView()) {
						recordToolBar.setVisible(false);
					}
				});
			}
		}

		/**
		 * Get toolbar of the tabpanel
		 * @return {@link ToolBar}
		 */
		public ToolBar getToolbar() {
			return toolbar;
		}

		/**
		 * set record navigation toolbar
		 * @param rtb
		 */
		public void setRecordToolbar(RecordToolbar rtb) {
			recordToolBar = rtb;
			Component parent = overflowPopup != null ? overflowPopup : toolbar;
			parent.appendChild(rtb);
			rtb.setVisible(false);
			if (overflowPopup == null)
				rtb.setSclass("adwindow-detailpane-adtab-grid-south");
		}

		/**
		 *
		 * @return {@link RecordToolbar}
		 */
		public RecordToolbar getRecordToolbar() {
			return recordToolBar;
		}

		/**
		 * Set paging control
		 * @param pagingControl
		 */
		public void setPagingControl(Div pagingControl) {
			Component parent = overflowPopup != null ? overflowPopup : toolbar;
			if ( pagingControl.getParent() != parent) {
				parent.appendChild(pagingControl);
				ZKUpdateUtil.setHflex(pagingControl, "0");
				if (overflowPopup == null)
					pagingControl.setSclass("adwindow-detailpane-adtab-grid-south");
			}
			this.pagingControl = pagingControl;
		}

		/**
		 *
		 * @return paging control
		 */
		public Div getPagingControl() {
			return pagingControl;
		}

		/**
		 * Get toolbar button by id
		 * @param id
		 * @return {@link ToolBarButton}
		 */
		public ToolBarButton getToolbarButton(String id) {
			Optional<ToolBarButton> optional = getToolbarButtons().stream().filter(e -> e.getId().equals(id)).findFirst();
			return optional.isPresent() ? optional.get() : null;
		}

		/**
		 *
		 * @return toolbar buttons from the detail toolbar
		 */
		private List<ToolBarButton> getToolbarButtons() {

			List<ToolBarButton> list = new ArrayList<>();

			for (Component c : toolbar.getChildren()) {
				if (c instanceof ToolBarButton)
					list.add((ToolBarButton) c);
			}

			return list;
		}

		/**
		 * Create overflow button (show more) for mobile client.
		 */
		private void createOverflowButton() {
			overflowButton = new A();
			overflowButton.setTooltiptext(Msg.getMsg(Env.getCtx(), "ShowMore"));
			overflowButton.setIconSclass(Icon.getIconSclass(Icon.SHOW_MORE));
			overflowButton.setSclass("font-icon-toolbar-button toolbar-button mobile-overflow-link");
			toolbar.appendChild(overflowButton);
			newOverflowPopup();
			toolbar.appendChild(overflowPopup);
			overflowButton.addEventListener(Events.ON_CLICK, e -> {
				Long ts = (Long) overflowPopup.removeAttribute("popup.close");
				if (ts != null) {
					if (System.currentTimeMillis() - ts.longValue() < 500) {
						return;
					}
				}
				overflowPopup.open(overflowButton, "after_end");
			});
		}

		/**
		 * Create new overflow popup
		 */
		private void newOverflowPopup() {
			overflowPopup = new Popup();
			overflowPopup.setHflex("min");
			overflowPopup.setVflex("min");
		}
	}

	/**
	 * Record navigation toolbar
	 * @author hengsin
	 *
	 */
	private static class RecordToolbar extends Hlayout {
		/**
		 * generated serial id
		 */
		private static final long serialVersionUID = -3369063577339438823L;

		private ToolBarButton btnFirst;
		private ToolBarButton btnPrevious;
		private ToolBarButton btnRecordInfo;
		private ToolBarButton btnNext;
		private ToolBarButton btnLast;
		private GridTab gridTab;

		/**
		 * @param gridTab
		 */
		private RecordToolbar(GridTab gridTab) {
			this.gridTab = gridTab;
			btnFirst = createButton("First", "First", "First");
			btnFirst.setTooltiptext(btnFirst.getTooltiptext()+"    Shift+Alt+Home");
			appendChild(btnFirst);
			btnFirst.addEventListener(Events.ON_CLICK, e -> {
				Event ne = new Event(DetailPane.ON_RECORD_NAVIGATE_EVENT, this, "first");
				Events.sendEvent(this, ne);
			});
			btnPrevious = createButton("Previous", "Previous", "Previous");
			btnPrevious.setTooltiptext(btnPrevious.getTooltiptext()+"    Shift+Alt+Left");
			appendChild(btnPrevious);
			btnPrevious.addEventListener(Events.ON_CLICK, e -> {
				Event ne = new Event(DetailPane.ON_RECORD_NAVIGATE_EVENT, this, "previous");
				Events.sendEvent(this, ne);
			});
			btnRecordInfo = new ToolBarButton();
			btnRecordInfo.setLabel("");
			btnRecordInfo.setTooltiptext(Util.cleanAmp(Msg.getMsg(Env.getCtx(), "Who")));
			btnRecordInfo.addEventListener(Events.ON_CLICK,  e -> {
				if (gridTab.isNew() || gridTab.getRowCount() == 0)
					return;
				DataStatusEvent dse = new DataStatusEvent(gridTab, gridTab.getRowCount(), gridTab.needSave(true, true), true, false);
				dse.AD_Table_ID = gridTab.getAD_Table_ID();
				gridTab.updateDataStatusEventProperties(dse);
				dse.setCurrentRow(gridTab.getCurrentRow());
				String title = Msg.getMsg(Env.getCtx(), "Who") + btnRecordInfo.getLabel();
				new WRecordInfo(title, dse, gridTab);
			});
			btnRecordInfo.setSclass("breadcrumb-record-info link");
			btnRecordInfo.setId("recordInfo");
			btnRecordInfo.setStyle("float: none; display: inline-flex; width: auto;");
			appendChild(btnRecordInfo);
			btnNext = createButton("Next", "Next", "Next");
			btnNext.setTooltiptext(btnNext.getTooltiptext()+"    Shift+Alt+Right");
			btnNext.addEventListener(Events.ON_CLICK, e -> {
				Event ne = new Event(DetailPane.ON_RECORD_NAVIGATE_EVENT, this, "next");
				Events.sendEvent(this, ne);
			});
			appendChild(btnNext);
			btnLast = createButton("Last", "Last", "Last");
			btnLast.setTooltiptext(btnLast.getTooltiptext()+"    Shift+Alt+End");
			btnLast.addEventListener(Events.ON_CLICK, e -> {
				Event ne = new Event(DetailPane.ON_RECORD_NAVIGATE_EVENT, this, "last");
				Events.sendEvent(this, ne);
			});
			appendChild(btnLast);
			this.setValign("middle");
		}

		/**
		 * Create toolbar button
		 * @param name
		 * @param image
		 * @param tooltip
		 * @return {@link ToolBarButton}
		 */
		private ToolBarButton createButton(String name, String image, String tooltip)
		{
			ToolBarButton btn = new ToolBarButton("");
			btn.setName("Btn"+name);
			btn.setId(name);
			String suffix = "16.png";
			if (ThemeManager.isUseFontIconForImage())
				btn.setIconSclass(Icon.getIconSclass(image+"Record"));
			else
				btn.setImage(ThemeManager.getThemeResource("images/"+image + suffix));
			btn.setTooltiptext(Msg.getMsg(Env.getCtx(),tooltip));
			btn.setSclass("breadcrumb-toolbar-button");

			this.appendChild(btn);
			//make toolbar button last to receive focus
			btn.setTabindex(0);
			btn.setDisabled(true);
			btn.setStyle("float: none");

			return btn;
		}

		/**
		 * Dynamic update state of toolbar buttons
		 */
		private void dynamicDisplay() {
			int rowCount = gridTab.getRowCount();
			int currentRow = gridTab.getCurrentRow()+1;
			btnRecordInfo.setLabel(currentRow+"/"+rowCount);
			btnFirst.setDisabled(currentRow<=1);
			btnPrevious.setDisabled(currentRow<=1);
			btnNext.setDisabled(currentRow==rowCount);
			btnLast.setDisabled(currentRow==rowCount);
			this.invalidate();
		}
	}
}