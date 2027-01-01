/******************************************************************************
 * Product: Posterita Ajax UI 												  *
 * Copyright (C) 2007 Posterita Ltd.  All Rights Reserved.                    *
 * This program is free software; you can redistribute it and/or modify it    *
 * under the terms version 2 of the GNU General Public License as published   *
 * by the Free Software Foundation. This program is distributed in the hope   *
 * that it will be useful, but WITHOUT ANY WARRANTY; without even the implied *
 * warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.           *
 * See the GNU General Public License for more details.                       *
 * You should have received a copy of the GNU General Public License along    *
 * with this program; if not, write to the Free Software Foundation, Inc.,    *
 * 59 Temple Place, Suite 330, Boston, MA 02111-1307 USA.                     *
 * For the text or an alternative of this public license, you may reach us    *
 * Posterita Ltd., 3, Draper Avenue, Quatre Bornes, Mauritius                 *
 * or via info@posterita.org or http://www.posterita.org/                     *
 *****************************************************************************/

package org.adempiere.webui.adwindow;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.logging.Level;

import org.adempiere.base.Core;
import org.adempiere.exceptions.AdempiereException;
import org.adempiere.util.Callback;
import org.adempiere.webui.AdempiereIdGenerator;
import org.adempiere.webui.AdempiereWebUI;
import org.adempiere.webui.ClientInfo;
import org.adempiere.webui.LayoutUtils;
import org.adempiere.webui.apps.CalloutDialog;
import org.adempiere.webui.component.Borderlayout;
import org.adempiere.webui.component.Column;
import org.adempiere.webui.component.Columns;
import org.adempiere.webui.component.EditorBox;
import org.adempiere.webui.component.Grid;
import org.adempiere.webui.component.Group;
import org.adempiere.webui.component.Label;
import org.adempiere.webui.component.NumberBox;
import org.adempiere.webui.component.Row;
import org.adempiere.webui.component.Rows;
import org.adempiere.webui.component.SimpleTreeModel;
import org.adempiere.webui.component.Tab;
import org.adempiere.webui.component.Tabbox;
import org.adempiere.webui.component.Tabpanel;
import org.adempiere.webui.component.Urlbox;
import org.adempiere.webui.editor.IZoomableEditor;
import org.adempiere.webui.editor.WButtonEditor;
import org.adempiere.webui.editor.WEditor;
import org.adempiere.webui.editor.WEditorPopupMenu;
import org.adempiere.webui.editor.WImageEditor;
import org.adempiere.webui.editor.WPaymentEditor;
import org.adempiere.webui.editor.WStringEditor;
import org.adempiere.webui.editor.WebEditorFactory;
import org.adempiere.webui.event.ActionEvent;
import org.adempiere.webui.event.ContextMenuListener;
import org.adempiere.webui.panel.HelpController;
import org.adempiere.webui.session.SessionManager;
import org.adempiere.webui.theme.ThemeManager;
import org.adempiere.webui.util.GridTabDataBinder;
import org.adempiere.webui.util.TreeUtils;
import org.adempiere.webui.util.ZKUpdateUtil;
import org.adempiere.webui.window.Dialog;
import org.compiere.model.DataStatusEvent;
import org.compiere.model.DataStatusListener;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.model.GridTable;
import org.compiere.model.GridWindow;
import org.compiere.model.I_AD_Preference;
import org.compiere.model.MColumn;
import org.compiere.model.MPreference;
import org.compiere.model.MQuery;
import org.compiere.model.MRole;
import org.compiere.model.MStyle;
import org.compiere.model.MSysConfig;
import org.compiere.model.MTab;
import org.compiere.model.MTable;
import org.compiere.model.MToolBarButton;
import org.compiere.model.MToolBarButtonRestrict;
import org.compiere.model.MTree;
import org.compiere.model.MTreeNode;
import org.compiere.model.MUserPreference;
import org.compiere.model.PO;
import org.compiere.model.Query;
import org.compiere.model.SystemProperties;
import org.compiere.model.X_AD_FieldGroup;
import org.compiere.model.X_AD_ToolBarButton;
import org.compiere.util.CCache;
import org.compiere.util.CLogger;
import org.compiere.util.DefaultEvaluatee;
import org.compiere.util.DisplayType;
import org.compiere.util.Env;
import org.compiere.util.Evaluatee;
import org.compiere.util.Msg;
import org.compiere.util.Util;
import org.zkoss.zhtml.Style;
import org.zkoss.zk.au.out.AuFocus;
import org.zkoss.zk.au.out.AuScript;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.Executions;
import org.zkoss.zk.ui.HtmlBasedComponent;
import org.zkoss.zk.ui.IdSpace;
import org.zkoss.zk.ui.Page;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.EventListener;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.event.OpenEvent;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.*;
import org.zkoss.zul.impl.XulElement;

/**
 * Panel for an AD_Tab content (AD_Tab + AD_Fields).
 *
 * @author <a href="mailto:agramdass@gmail.com">Ashley G Ramdass</a>
 * @date Feb 25, 2007
 *
 * @author Low Heng Sin
 */
public class ADTabpanel extends Div implements Evaluatee, EventListener<Event>,
DataStatusListener, IADTabpanel, IdSpace, IFieldEditorContainer
{
	//css for slide animation
	private static final String SLIDE_LEFT_IN_CSS = "slide-left-in";

	protected static final String SLIDE_LEFT_OUT_CSS = "slide-left-out";

	private static final String SLIDE_RIGHT_IN_CSS = "slide-right-in";

	protected static final String SLIDE_RIGHT_OUT_CSS = "slide-right-out";

	/**
	 * generated serial id
	 */
	private static final long serialVersionUID = -5335610241895151024L;

	/** event to save open/close state of detail pane as user preference for ad window **/
	private static final String ON_SAVE_OPEN_PREFERENCE_EVENT = "onSaveOpenPreference";

	/** post init event for tab panel **/
	public static final String ON_POST_INIT_EVENT = "onPostInit";

	/** event after tab panel had switch presentation between form and list view **/
	public static final String ON_SWITCH_VIEW_EVENT = "onSwitchView";

	/** Event after execution of {@link #dynamicDisplay(int)} **/
	public static final String ON_DYNAMIC_DISPLAY_EVENT = "onDynamicDisplay";
	
	/** defer event to set selected tree node **/
	private static final String ON_DEFER_SET_SELECTED_NODE = "onDeferSetSelectedNode";
	
	/** ADTabpanel attribute to prevent ON_DEFER_SET_SELECTED_NODE event posted twice within 1 execution **/
	private static final String ON_DEFER_SET_SELECTED_NODE_ATTR = "onDeferSetSelectedNode.Event.Posted";
	
	private static final CLogger logger;
	public static final String ON_SWIPE_RIGHT = "onSwipeRight";
	public static final String ON_SWIPE_LEFT = "onSwipeLeft";

	/** MR KeyPunch (AD_Window_ID 1000002) - Batch Info tab. Opens blank instead of
	 *  auto-loading a row; user must use the Filter button to load a batch. */
	private static final int MR_KEYPUNCH_BATCH_INFO_TAB_ID = 1000008;

	static
    {
        logger = CLogger.getCLogger(ADTabpanel.class);
    }

    private GridTab           gridTab;

	private GridWindow        gridWindow;

	/** AD Window content part that own this ADTabpanel instance **/
    private AbstractADWindowContent      windowPanel;

    private int               windowNo;

    /** form view for center of {@link #formContainer} **/
    protected Grid              form;

    /** field editors **/
    private ArrayList<WEditor> editors = new ArrayList<WEditor>();
    
    /** components for field editors **/
    private ArrayList<Component> editorComps = new ArrayList<Component>();
    
    /** editor toolbar buttons**/
    private ArrayList<WButtonEditor> toolbarButtonEditors = new ArrayList<WButtonEditor>();
    
    /** toolbar buttons for AD_ToolBarButton **/
    private ArrayList<ToolbarProcessButton> toolbarProcessButtons = new ArrayList<ToolbarProcessButton>();

    /** true if UI have been created for form and list **/
    private boolean			  uiCreated = false;

    /** list view for center of {@link #formContainer} **/
    private GridView		  listPanel;

    /** content rows for group (Group Name:List of Rows) **/
    private Map<String, List<Row>> fieldGroupContents;

    /** header row for group **/
    private Map<String, List<org.zkoss.zul.Row>> fieldGroupHeaders;
    
    /** tabs for group (for tab type field group) **/
    private Map<String, List<Tab>> fieldGroupTabHeaders;

    /** all rows for current group (regardless of field group type) **/
	private ArrayList<Row> rowList;

	/** all collapsible groups **/
	protected List<Group> allCollapsibleGroups;

	/** main layout for header (center), tree (west) and detail pane (south) **/
	private Borderlayout formContainer = null;

	/** Tree panel for west of {@link #formContainer} **/
	private ADTreePanel treePanel = null;

	/** Sync field editor changes to GridField **/
	private GridTabDataBinder dataBinder;

	/** true if tab have been activated **/
	protected boolean activated = false;

	/**
	 * current group for collapsible type field group 
	 */
	private Group currentGroup;

	/** Panel for child tabs, south of {@link #formContainer} **/
	private DetailPane detailPane;

	/** true if this ADTabpanel instance is own by detail pane **/
	private boolean detailPaneMode;

	/** tab no within an AD Window (sequence start from 0) **/
	private int tabNo;
	
	/** Default focus field		*/
	private WEditor	defaultFocusField = null;

	/** number of columns for {@link #form} **/
	private int numberOfFormColumns;

	/** event to toggle between form and list view **/
	public static final String ON_TOGGLE_EVENT = "onToggle";

	/** default width for west tree panel **/
	private static final String DEFAULT_PANEL_WIDTH = "300px";

	private static CCache<Integer, Boolean> quickFormCache = new CCache<Integer, Boolean>(null, "QuickForm", 20, false);
	
	/** Tab Box for Tab Type Field Groups */
	private Tabbox tabbox = new Tabbox();
	/** List of Grid/Form for tab type field group */
	private List<Grid> tabGroupForms;
	/** Current Rows for tab type field group */
	private Rows currentTabGroupRows;

	/** Event for south of {@link #formContainer} **/
	private static enum SouthEvent {
    	SLIDE(),
    	OPEN(),
    	CLOSE();
    	
		private SouthEvent() {}
    }
	
	/**
	 * default constructor
	 */
	public ADTabpanel()
	{
        init();
    }

	/**
	 * Initialize components and event listeners
	 */
    private void init()
    {
        initComponents();
        addEventListener(ON_DEFER_SET_SELECTED_NODE, this);
        addEventListener(WPaymentEditor.ON_SAVE_PAYMENT, this);
        
        addEventListener(ON_ACTIVATE_EVENT, new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				removeAttribute(ATTR_ON_ACTIVATE_POSTED);
			}
		});
        addEventListener(ON_POST_INIT_EVENT, this);
        addEventListener(ON_SAVE_OPEN_PREFERENCE_EVENT, this);
        if (ClientInfo.isMobile())
        	ClientInfo.onClientInfo(this, this::onClientInfo);
    }

    /**
     * Create new {@link #form} and {@link #listPanel} instance.
     */
    private void initComponents()
    {
    	LayoutUtils.addSclass("adtab-content", this);

    	ZKUpdateUtil.setWidth(this, "100%");
    	
        form = new Grid();
        ZKUpdateUtil.setHflex(form, "1");
        ZKUpdateUtil.setHeight(form, null);
        form.setVflex(false);
        form.setSclass("grid-layout adwindow-form");
        form.setClientAttribute(AdempiereWebUI.WIDGET_INSTANCE_NAME, "form");
        //swipe listener for mobile
        if (ClientInfo.isMobile())
        {
	        form.addEventListener(ON_SWIPE_RIGHT, e -> {
	        	if (windowPanel != null && windowPanel.getBreadCrumb() != null && windowPanel.getBreadCrumb().isPreviousEnabled())
	        	{
	        		windowPanel.saveAndNavigate(b -> {
	        			if (b) {
	        				LayoutUtils.addSclass(SLIDE_RIGHT_OUT_CSS, form);
	    					windowPanel.onPrevious();
	        			}
	        		});	        		
	        	}
	        });
	        form.addEventListener(ON_SWIPE_LEFT, e -> {
	        	if (windowPanel != null && windowPanel.getBreadCrumb() != null && windowPanel.getBreadCrumb().isNextEnabled())
	        	{
	        		windowPanel.saveAndNavigate(b -> {
	        			if (b) {
	        				LayoutUtils.addSclass(SLIDE_LEFT_OUT_CSS, form);	        	
	    					windowPanel.onNext();
	        			}
	        		});	        		
	        	}
	        });
        }
        
        listPanel = new GridView();
        if( "Y".equals(Env.getContext(Env.getCtx(), "P|ToggleOnDoubleClick")) )
        	listPanel.getListbox().addEventListener(Events.ON_DOUBLE_CLICK, this);
    }

    /**
     * Setup client side form swipe listener for mobile.<br/>
     * Send onSwipeRight and onSwipeLeft event to target component.
	 * @param form Target component for onSwipeRight and onSwipeLeft event
     */
	public void setupFormSwipeListener(HtmlBasedComponent form) {
		String uuid = form.getUuid();
		StringBuilder script = new StringBuilder("(function(){let w=zk.Widget.$('")
				.append(uuid)
				.append("');");
		script.append("jq(w).on('touchstart', function(e) {let w=zk.Widget.$(this);w._touchstart=e;});");
		script.append("jq(w).on('touchmove', function(e) {let w=zk.Widget.$(this);w._touchmove=e;});");
		script.append("jq(w).on('touchend', function(e) {let w=zk.Widget.$(this);let ts = w._touchstart; let tl = w._touchmove;"
				+ "w._touchstart=null;w._touchmove=null;"
				+ "if (ts && tl) {"
				+ "if (ts.originalEvent) ts = ts.originalEvent;"
				+ "if (tl.originalEvent) tl = tl.originalEvent;"
				+ "if (ts.changedTouches && ts.changedTouches.length==1 && tl.changedTouches && tl.changedTouches.length==1) {"
				+ "let diff=(tl.timeStamp-ts.timeStamp)/1000;if (diff > 1) return;"
				+ "let diffx=tl.changedTouches[0].pageX-ts.changedTouches[0].pageX;"
				+ "let diffy=tl.changedTouches[0].pageY-ts.changedTouches[0].pageY;"
				+ "if (Math.abs(diffx) >= 100 && Math.abs(diffy) < 80) {"
				+ "if (diffx > 0) {let event = new zk.Event(w, 'onSwipeRight', null, {toServer: true});zAu.send(event);} "
				+ "else {let event = new zk.Event(w, 'onSwipeLeft', null, {toServer: true});zAu.send(event);}"
				+ "}"
				+ "}"
				+ "}"
				+ "});");
		script.append("})()");
		Clients.response(new AuScript(script.toString()));
	}
    
    @Override
    public void setDetailPane(DetailPane component) {
		detailPane = component;

		Borderlayout borderLayout = formContainer;
		South south = borderLayout.getSouth();
		if (south == null) {
			south = new South();
			LayoutUtils.addSlideSclass(south);
			borderLayout.appendChild(south);
			south.addEventListener(Events.ON_OPEN, this);
			south.addEventListener(Events.ON_SLIDE, this);
		}
		south.appendChild(component);

		south.setCollapsible(true);
		south.setSplittable(true);
		south.setOpen(isOpenDetailPane());
		south.setSclass("adwindow-gridview-detail");
		// South starts hidden — user opens it via the ⇓ toolbar button.
		south.setVisible(false);
		detailPane.setVisible(false);
    }
    
    @Override
    public DetailPane getDetailPane() {
    	return detailPane;
    }
    
    /**
     * Initialize tab panel layout ({@link #formContainer} and listeners
     * @param winPanel
     * @param gridTab
     */
    public void init(AbstractADWindowContent winPanel, GridTab gridTab)
    {
        this.gridWindow = gridTab.getGridWindow();
        this.windowNo = gridWindow.getWindowNo();
        this.gridTab = gridTab;
        // callout dialog ask for input - devCoffee #3390
        gridTab.setCalloutUI(new CalloutDialog(Executions.getCurrent().getDesktop(), windowNo));
        this.windowPanel = winPanel;
        gridTab.addDataStatusListener(this);
        this.dataBinder = new GridTabDataBinder(gridTab);

        this.getChildren().clear();

		if (SystemProperties.isZkUnitTest())
			setId(AdempiereIdGenerator.escapeId(gridTab.getName()));

        int AD_Tree_ID = 0;
		if (gridTab.isTreeTab())
			AD_Tree_ID = MTree.getDefaultAD_Tree_ID (
				Env.getAD_Client_ID(Env.getCtx()), gridTab.getKeyColumnName());

		if (gridTab.isTreeTab() && AD_Tree_ID != 0)
		{
			Borderlayout layout = new Borderlayout();
			layout.setParent(this);
			layout.setSclass("adtab-form-borderlayout");
			if (ClientInfo.isMobile())
				LayoutUtils.addSclass("mobile", layout);
			
			treePanel = new ADTreePanel(windowNo, gridTab.getTabNo());
			West west = new West();
			west.appendChild(treePanel);
			ZKUpdateUtil.setWidth(west, widthTreePanel());
			west.setCollapsible(true);
			west.setSplittable(true);
			west.setAutoscroll(true);
			layout.appendChild(west);
			LayoutUtils.addSlideSclass(west);
			if (isMobile()) {
				west.setOpen(false);
				LayoutUtils.addSclass("slide", west);
			}

			Center center = new Center();
			Vlayout div = new Vlayout();
			div.appendChild(form);
			center.appendChild(div);
			ZKUpdateUtil.setVflex(div, "1");
			ZKUpdateUtil.setHflex(div, "1");
			div.setSclass("adtab-form");
			div.setStyle("overflow-y: visible;");
			div.setSpacing("0px");
			layout.appendChild(center);

			formContainer = layout;
			treePanel.getTree().addEventListener(Events.ON_SELECT, this);
			
		}
		else
		{
			Vlayout div = new Vlayout();
			div.setSclass("adtab-form");
			div.appendChild(form);
			div.setStyle("overflow-y: visible;");
			ZKUpdateUtil.setVflex(div, "1");
			ZKUpdateUtil.setWidth(div, "100%");
			div.setSpacing("0px");
						
			Borderlayout layout = new Borderlayout();
			layout.setParent(this);
			layout.setSclass("adtab-form-borderlayout");
			if (ClientInfo.isMobile())
				LayoutUtils.addSclass("mobile", layout);
						
			Center center = new Center();
			layout.appendChild(center);
			center.appendChild(div);
			formContainer = layout;			
		}
		
		form.getParent().appendChild(tabbox);
		setGroupTabboxVisibility();
		ZKUpdateUtil.setWidth(tabbox, "100%");
		tabbox.setStyle("margin: 20px 0px 20px 0px; padding: 0px 20px 0px 20px; ");
		if (ClientInfo.isMobile()) {
			tabbox.setStyle("");
			tabbox.setMold("accordion");
		}
		

		form.getParent().appendChild(listPanel);
        listPanel.setVisible(false);
        listPanel.setWindowNo(windowNo);
        listPanel.setADWindowPanel(winPanel);

    }

    @Override
    public void createUI()
    {
    	createUI(false);
    }

	private boolean isLabelAboveInput() {
		if (isMobile())
			if (ClientInfo.maxWidth(ClientInfo.EXTRA_SMALL_WIDTH - 1))
				return MSysConfig.getBooleanValue(MSysConfig.ZK_FIELD_MOBILE_SMALL_WIDTH_LABEL_ABOVE_INPUT, true, Env.getAD_Client_ID(Env.getCtx()));
			else
				return MSysConfig.getBooleanValue(MSysConfig.ZK_FIELD_MOBILE_LABEL_ABOVE_INPUT, false, Env.getAD_Client_ID(Env.getCtx()));
		else
			return MSysConfig.getBooleanValue(MSysConfig.ZK_FIELD_LABEL_ABOVE_INPUT, false, Env.getAD_Client_ID(Env.getCtx()));
	}

    /**
     * Create UI for AD_Fields
     * @param update true if it is update instead of create new
     */
    protected void createUI(boolean update)
    {
    	if (update) 
    	{
    		if (!uiCreated) return;
    	}
    	else
    	{
    		if (uiCreated) return;
    		uiCreated = true;
    	}
    	
    	fieldGroupContents = new HashMap<String, List<Row>>();
    	fieldGroupHeaders = new HashMap<String, List<org.zkoss.zul.Row>>();
    	allCollapsibleGroups = new ArrayList<Group>();
    	
    	tabGroupForms = new ArrayList<Grid>();
    	fieldGroupTabHeaders = new HashMap<String, List<Tab>>();

		// number of form columns
    	int numCols=gridTab.getNumColumns();
    	if (numCols <= 0) { 
    		numCols=6;
    	}

		//adapt layout for phone and tablet
		int diffWithConfigureColumns = 0;
		if (isMobile())
		{
			if (ClientInfo.maxWidth(ClientInfo.EXTRA_SMALL_WIDTH-1)) {
				int limit = isLabelAboveInput() ? 1 : 3;
	    		if (numCols > limit) {
	    			diffWithConfigureColumns = numCols - limit;
	    			numCols=limit;
	    		}
	    	} else if (ClientInfo.maxWidth(ClientInfo.MEDIUM_WIDTH-1)) {
	    		if (numCols > 6) {
	    			diffWithConfigureColumns = numCols - 6;
	    			numCols=6;
	    		}
	    	}			
		}
    	
    	this.numberOfFormColumns = numCols;
    	
    	if (update)
    		form.getColumns().detach();
    	// set size in percentage per column leaving a MARGIN on right
    	Columns columns = new Columns();    	
    	form.appendChild(columns);
		// margin on right not needed for label above input layout
    	double equalWidth = (isLabelAboveInput() ? 100.00d : 95.00d) / numCols;
    	DecimalFormat decimalFormat = new DecimalFormat("0.00");
    	decimalFormat.setRoundingMode(RoundingMode.DOWN);
    	String columnWidth = decimalFormat.format(equalWidth);

    	for (int h=0;h<(isLabelAboveInput() ? numCols : numCols+1);h++){
    		Column col = new Column();
    		if (h == numCols && !isLabelAboveInput()) {
    			ZKUpdateUtil.setWidth(col, "5%");
    		} else {
    			ZKUpdateUtil.setWidth(col, columnWidth + "%");
    		}
    		columns.appendChild(col);
    	}

    	if (update) {
    		form.getRows().detach();
    		rowList = null;
    		currentGroup = null;
    	}

		if (isLabelAboveInput())
			LayoutUtils.addSclass("form-label-above-input", form);

    	Rows rows = form.newRows();
        GridField fields[] = gridTab.getFields();
        Row row = new Row();
		// current x pointer
        int actualxpos = 0;

        String currentFieldGroup = null;
        for (int i = 0; i < fields.length; i++)
        {
        	GridField field = fields[i];
        	if (!field.isDisplayed())
        		continue;

        	if (field.isToolbarButton()) {
        		WButtonEditor editor = null;
        		if (update)
        			editor = (WButtonEditor) findEditor(field);
        		else
        			editor = (WButtonEditor) WebEditorFactory.getEditor(gridTab, field, false);

        		if (editor != null) {
        			if (!update) {
	        			if (windowPanel != null)
	    					editor.addActionListener(windowPanel);
	        			editor.setGridTab(this.getGridTab());
	        			editor.setADTabpanel(this);
	        			field.addPropertyChangeListener(editor);
	        			editors.add(editor);
	        			editor.getComponent().setId(field.getColumnName());
	        			toolbarButtonEditors.add(editor);
        			}
                	if (field.isToolbarOnlyButton())
                		continue;
        		}
        	}

        	// field group
        	String fieldGroup = field.getFieldGroup();
        	if (!Util.isEmpty(fieldGroup) && !fieldGroup.equals(currentFieldGroup)
        		&& !X_AD_FieldGroup.FIELDGROUPTYPE_DoNothing.equals(field.getFieldGroupType())) // group changed
        	{
        		currentFieldGroup = fieldGroup;

				// fill remaining columns before moving to next row
        		if (!isLabelAboveInput() && numCols - actualxpos + 1 > 0)
        			row.appendCellChild(createSpacer(), numCols - actualxpos + 1);
				else if (isLabelAboveInput() && (numCols - (actualxpos + 1) > 0))
					row.appendCellChild(createSpacer(), numCols - (actualxpos + 1));
				// tab or non tab field group
        		if (currentTabGroupRows != null) {
        			currentTabGroupRows.appendChild(row);
        		} else {
            		row.setGroup(currentGroup);
            		rows.appendChild(row);
        		}

                if (rowList != null)
        			rowList.add(row);

        		List<org.zkoss.zul.Row> headerRows = new ArrayList<org.zkoss.zul.Row>();
        		fieldGroupHeaders.put(fieldGroup, headerRows);

        		rowList = new ArrayList<Row>();
        		fieldGroupContents.put(fieldGroup, rowList);

        		if (X_AD_FieldGroup.FIELDGROUPTYPE_Label.equals(field.getFieldGroupType()))
        		{
					// non collapsible group
        			row = new Row();
        			Label groupLabel = new Label(fieldGroup);
        			row.appendCellChild(groupLabel, numCols);
        			rows.appendChild(row);
        			headerRows.add(row);

        			row = new Row();
        			Separator separator = new Separator();
        			separator.setBar(true);
        			row.appendCellChild(separator, numCols);
        			rows.appendChild(row);
        			headerRows.add(row);
        			currentGroup = null;
        			currentTabGroupRows = null;
        		} else if(X_AD_FieldGroup.FIELDGROUPTYPE_Tab.equals(field.getFieldGroupType())) {
        			// Create New Tab for FieldGroup
            		List<Tab> headerTabs = new ArrayList<Tab>();
            		fieldGroupTabHeaders.put(fieldGroup, headerTabs);

        			Tabs tabs = tabbox.getTabs();
    				if (tabs == null) {
    					tabs = new Tabs();
    					tabbox.appendChild(tabs);
    					setGroupTabboxVisibility();
    				}
    				Tab tab = new Tab(fieldGroup);
    				tabs.appendChild(tab);
    				headerTabs.add(tab);

    				Grid tabForm = new Grid();
    				tabGroupForms.add(tabForm);
    				ZKUpdateUtil.setHflex(tabForm, "1");
    			    ZKUpdateUtil.setHeight(tabForm, null);
    			    tabForm.setVflex(false);
    			    tabForm.setSclass("grid-layout adwindow-form");

    		    	Columns tabColumns = new Columns();
    		    	tabForm.appendChild(tabColumns);
    		    	double tabEqualWidth = 95.5d / numCols;
    		    	DecimalFormat tabDecimalFormat = new DecimalFormat("0.00");
    		    	decimalFormat.setRoundingMode(RoundingMode.DOWN);
    		    	String tabColumnWidth = tabDecimalFormat.format(tabEqualWidth);
    		    	for (int h=0;h<numCols+1;h++){
    		    		Column col = new Column();
    		    		if (h == numCols) {
    		    			ZKUpdateUtil.setWidth(col, "4.5%");
    		    		} else {
    		    			ZKUpdateUtil.setWidth(col, tabColumnWidth + "%");
    		    		}
    		    		tabColumns.appendChild(col);
    		    	}

    		    	tabForm.appendChild(tabColumns);

    			    Rows tabRows = tabForm.newRows();

    				Tabpanels tabpanels = tabbox.getTabpanels();
    				if (tabpanels == null) {
    					tabpanels = new Tabpanels();
    					ZKUpdateUtil.setWidth(tabpanels, "100%");
    					tabbox.appendChild(tabpanels);
    				}
    				Tabpanel tp = new Tabpanel();
    				tabpanels.appendChild(tp);
    			    tp.setStyle(" padding: 20px 0px 20px 0px; ");
    				tp.appendChild(tabForm);

    				currentGroup = null;
    				currentTabGroupRows = tabRows;
        		}
        		else
        		{
					// collapsible group
        			Group rowg = new Group(fieldGroup);
        			Cell cell = (Cell) rowg.getFirstChild();
        			cell.setSclass("z-group-inner");
        			cell.setColspan(numCols+1);

    				allCollapsibleGroups.add(rowg);
        			if (X_AD_FieldGroup.FIELDGROUPTYPE_Tab.equals(field.getFieldGroupType()) || field.getIsCollapsedByDefault())
        			{
        				rowg.setOpen(false);
        			}
        			currentTabGroupRows = null;
        			currentGroup = rowg;
        			rows.appendChild(rowg);
        			headerRows.add(rowg);
        		}

        		row = new Row();
        		actualxpos = 0;
        	}

			boolean paintLabel = ! (field.getDisplayType() == DisplayType.Button || field.getDisplayType() == DisplayType.YesNo || field.isFieldOnly());
        	// get the column span for field
			int columnSpan = field.getColumnSpan();
			// get x position define at AD_Field
        	int xpos = field.getXPosition();
        	if (xpos + columnSpan > numCols && diffWithConfigureColumns > 0)
        	{
        		xpos = xpos - diffWithConfigureColumns;
        		if (xpos <= 0)
        			xpos = 1;
				if (xpos > 1 && numCols == 3 && isLabelAboveInput())
					xpos = 1;
        		else if (xpos == 1 && !paintLabel && !isLabelAboveInput())
        			xpos = 2;
        	}

			// condition to start new row
        	if (xpos <= actualxpos) {
        		// Fill remaining columns with spacers before moving to next row
        		if (!isLabelAboveInput() && (numCols - actualxpos + 1 > 0))
        			row.appendCellChild(createSpacer(), numCols - actualxpos + 1);
				else if (isLabelAboveInput() && (numCols - (actualxpos + 1) > 0))
					row.appendCellChild(createSpacer(), numCols - (actualxpos + 1));
        		// Tab Group vs Grid Group
        		if (currentTabGroupRows != null) {
        			currentTabGroupRows.appendChild(row);
        		} else {
        			row.setGroup(currentGroup);
            		rows.appendChild(row);
        		}
                if (rowList != null)
        			rowList.add(row);
				// start new row
        		row=new Row();
        		actualxpos = 0;
        	}
    		// Fill left side of field with space (if needed)
        	if (!isLabelAboveInput() && (xpos-1 - actualxpos > 0))
        		row.appendCellChild(createSpacer(), xpos-1 - actualxpos);

        	// Ensure column span doesn't exceed remaining number of columns
			int remainCols = numCols - actualxpos;
    		if (columnSpan > remainCols)
    			columnSpan = remainCols-1 > 0 ? remainCols-1 : 1;

			// move current x pointer
        	if (field.isHeading())
        		actualxpos = xpos;
        	else
        		actualxpos = xpos + columnSpan-1 + (paintLabel && !isLabelAboveInput() ? 1 : 0);

        	if (! field.isHeading()) {
        		WEditor editor = update ? findEditor(field) : WebEditorFactory.getEditor(gridTab, field, false);

        		if (editor != null) // Not heading only
        		{
        			if (!update)
        			{
        				String entityTypeInf = Env.IsShowTechnicalInfOnHelp(Env.getCtx())?"this.fieldEntityType());":"'');";
        				editor.getComponent().setWidgetOverride("fieldHeader", HelpController.escapeJavascriptContent(field.getHeader()));
        				editor.getComponent().setWidgetOverride("fieldDescription", HelpController.escapeJavascriptContent(field.getDescription()));
        				editor.getComponent().setWidgetOverride("fieldHelp", HelpController.escapeJavascriptContent(field.getHelp()));
        				editor.getComponent().setWidgetOverride("fieldEntityType", HelpController.escapeJavascriptContent(field.getEntityType()));
        				editor.getComponent().setWidgetListener("onFocus", "zWatch.fire('onFieldTooltip', this, null, this.fieldHeader(), this.fieldDescription(), this.fieldHelp(),"+entityTypeInf);

        				editor.setGridTab(this.getGridTab());
        				field.addPropertyChangeListener(editor);
        				editors.add(editor);
        				editorComps.add(editor.getComponent());
        			}
        			if (paintLabel) {
        				Div div = new Div();
        				div.setSclass("form-label");
        				Label label = editor.getLabel();
        				div.appendChild(label);
        				if (label.getDecorator() != null)
        					div.appendChild(label.getDecorator());
						if (isLabelAboveInput()) {
							Div editorDiv = new Div();
							editorDiv.appendChild(div);
							editorDiv.appendChild(editor.getComponent());
							row.appendCellChild(editorDiv, columnSpan);
							row.getLastCell().setSclass("form-label-above-input");
							// with label on top, space between field move from right align label to right side of input
							if (numCols > 1)
								row.appendCellChild(createSpacer(), 1);
						} else {
							row.appendCellChild(div, 1);
						}
        			}

					if (!paintLabel) {
						// no label, input only
						row.appendCellChild(editor.getComponent(), columnSpan);
						if (isLabelAboveInput()) {
							row.appendCellChild(createSpacer(), 1);
							row.setValign("bottom");
						}
					} else if (!isLabelAboveInput()) {
						row.appendCellChild(editor.getComponent(), columnSpan);
					}
        			//to support float/absolute editor
        			row.getLastCell().setStyle("position: relative; overflow: visible;");

        			if (!update)
        			{
	        			if (editor instanceof WButtonEditor)
	        			{
	        				// LESCO UI 12: Window UI Customization Shortcut Key (Alt+Shift+key), Tab View and Consolidated View
	        				lescoApplyShortcutKey((WButtonEditor) editor, field);
	        				if (gridTab.getAD_Tab_ID() == MR_KEYPUNCH_BATCH_INFO_TAB_ID
	        						&& "Filter".equals(field.getColumnName()))
	        				{
	        					// Bypass the standard windowPanel button pipeline (actionButton0() errors out
	        					// with "SaveErrorRowNotFound" against a blank/no-current-row tab); this is a
	        					// pure read/requery action, not a document action or process
	        					((WButtonEditor)editor).addActionListener(this::onFilterButtonClick);
	        				}
	        				else if (windowPanel != null)
	        				{
	        					((WButtonEditor)editor).addActionListener(windowPanel);
	        				}
	        			}
	        			else
	        			{
	        				editor.addValueChangeListener(dataBinder);
	        			}
        			}

        			//	Default Focus
        			if (defaultFocusField == null && field.isDefaultFocus())
        				defaultFocusField = editor;

        			if (!update)
        			{
	        			//stretch component to fill grid cell
	        			editor.fillHorizontal();

	        			Component fellow = editor.getComponent().getFellowIfAny(field.getColumnName());
	        			if (fellow == null) {
	        				editor.getComponent().setId(field.getColumnName());
	        			}

	        			//setup editor context menu
	        			WEditorPopupMenu popupMenu = editor.getPopupMenu();
	        			if (popupMenu == null)
	        			{
	        				popupMenu = new WEditorPopupMenu(false, false, false, false, false, false, null);
	        			}
	        			if (popupMenu != null)
	        			{
	        				if (editor instanceof ContextMenuListener)
	        					popupMenu.addMenuListener((ContextMenuListener)editor);
	        				popupMenu.setId(field.getColumnName()+"-popup");
	        				this.appendChild(popupMenu);
	        				if (!field.isFieldOnly())
	        				{
	        					Label label = editor.getLabel();
	        					if (ClientInfo.isMobile())
	        					{
	        						WEditorPopupMenu finalPopupMenu = popupMenu;
	        						label.addEventListener(Events.ON_CLICK, evt-> finalPopupMenu.open(label, "after_start"));
	        					}
	        					else
	        					{
		        					if (popupMenu.isZoomEnabled() && editor instanceof IZoomableEditor)
		        					{
		        						label.addEventListener(Events.ON_CLICK, new ZoomListener((IZoomableEditor) editor));
		        					}

		        					popupMenu.addContextElement(label);
	        					}
	        				}
	        				popupMenu.addSuggestion(field);
	        				if(!ClientInfo.isMobile())
	        				{
	        					if (editor.getComponent() instanceof XulElement)
	        					{
	        						popupMenu.addContextElement((XulElement) editor.getComponent());
	        					}
	        				}
	        			}
        			}
        		}
        	}
        	else // just heading
        	{
        		//display just a label if we are "heading only"
        		Label label = new Label(field.getHeader());
        		Div div = new Div();
        		div.setSclass("form-label-heading");
        		if (field.getAD_LabelStyle_ID() > 0) {
            		MStyle style = MStyle.get(Env.getCtx(), field.getAD_LabelStyle_ID());
            		String cssStyle = style.buildStyle(ThemeManager.getTheme(), field);
            		if (MStyle.isSClass(cssStyle)) {
    					String sclass = cssStyle.substring(MStyle.SCLASS_PREFIX.length());
    					div.setSclass(sclass);
    				} else if (MStyle.isZClass(cssStyle)) {
    					String zclass = cssStyle.substring(MStyle.ZCLASS_PREFIX.length());
    					div.setZclass(zclass);
    				} else {
    					div.setStyle(cssStyle);
    				}
        		}

        		row.appendCellChild(createSpacer());
        		div.appendChild(label);
        		row.appendCellChild(div);
        	}
        }

		// fill remaining columns
		if (!isLabelAboveInput() && numCols - actualxpos + 1 > 0)
			row.appendCellChild(createSpacer(), numCols - actualxpos + 1);
		else if (isLabelAboveInput() && (numCols - (actualxpos + 1) > 0))
			row.appendCellChild(createSpacer(), numCols - (actualxpos + 1));
		// Tab Group vs Grid Group
		if (currentTabGroupRows != null) {
			currentTabGroupRows.appendChild(row);
		} else {
			row.setGroup(currentGroup);
			rows.appendChild(row);
		}
        if (rowList != null)
			rowList.add(row);

        if (!update)
        	loadToolbarButtons();

        //create tree
        if (!update && gridTab.isTreeTab() && treePanel != null) {
        	int AD_Tree_ID = Env.getContextAsInt (Env.getCtx(), getWindowNo(), "AD_Tree_ID", true);
        	int AD_Tree_ID_Default = MTree.getDefaultAD_Tree_ID (Env.getAD_Client_ID(Env.getCtx()), gridTab.getKeyColumnName());

    		if (AD_Tree_ID != 0) {
    			treePanel.initTree(AD_Tree_ID, windowNo);
    			Events.echoEvent(ON_DEFER_SET_SELECTED_NODE, this, null);
    		} else if (AD_Tree_ID_Default != 0) {
    			int linkColId = MTree.get(Env.getCtx(), AD_Tree_ID_Default, null).getParent_Column_ID();
    			String linkColName = null;
    			int linkID = 0;
    			if (linkColId > 0) {
    				linkColName = MColumn.getColumnName(Env.getCtx(), linkColId);
    				linkID = Env.getContextAsInt(Env.getCtx(), windowNo, linkColName, true);
    			}
    			treePanel.initTree(AD_Tree_ID_Default, windowNo, linkColName, linkID);
    			Events.echoEvent(ON_DEFER_SET_SELECTED_NODE, this, null);
    		}
        }

        if (!update && !gridTab.isSingleRow() && !isGridView())
        	switchRowPresentation();

    }

    /**
     * Find editor for field
     * @param field
     * @return {@link WEditor} or null if not found
     */
	private WEditor findEditor(GridField field) {
		for(WEditor editor : editors) {
			if (editor.getGridField() == field)
				return editor;
		}
		return null;
	}

	/**
	 * Filter button handler for MR KeyPunch (AD_Tab_ID 1000008) Batch Info tab - looks up
	 * an existing batch by Consumer Number (column "Reference") and displays it, along with
	 * its Meter Readings, without creating or altering any AL_MRBatchInfo/AL_MRMeterReading
	 * row. Reads the typed value directly off the Textbox component rather than the
	 * GridField, since GridTable.setValueAt() no-ops while the tab has zero rows.
	 * <p>
	 * If a batch is already loaded from a previous search, whatever was typed into Consumer
	 * Number since then is a new search term, not an edit to that batch - so any unsaved
	 * change on the current row is discarded via {@link GridTab#dataIgnore()} before running
	 * the new query. Without this, re-running the query would implicitly save the pending
	 * edit into the previously loaded batch's real Reference column.
	 * @param event
	 */
	private void onFilterButtonClick(ActionEvent event)
	{
		GridField referenceField = gridTab.getField("Reference");
		if (referenceField == null)
			return;

		WEditor editor = findEditor(referenceField);
		if (!(editor instanceof WStringEditor))
			return;

		String typedValue = ((WStringEditor) editor).getComponent().getValue();
		if (typedValue == null || typedValue.trim().isEmpty())
			return;
		typedValue = typedValue.trim();

		if (gridTab.getRowCount() > 0)
			gridTab.dataIgnore(); // discard any unsaved edit on the currently loaded row - never save it

		MQuery filterQuery = new MQuery(gridTab.getTableName());
		filterQuery.addRestriction("Reference", MQuery.ILIKE, typedValue, "Consumer Number", typedValue);
		gridTab.setQuery(filterQuery);
		query(false, 0, gridTab.getMaxQueryRecords());

		if (gridTab.getRowCount() == 0)
		{
			Clients.showNotification("No batch found for Consumer Number '" + typedValue + "'",
					Clients.NOTIFICATION_TYPE_INFO, editor.getComponent(), "before_end", 3500, true);
		}
	}

	/**
	 * load toolbar buttons from AD_ToolBarButton
	 */
	private void loadToolbarButtons() {
		//get extra toolbar process buttons
        MToolBarButton[] mToolbarButtons = MToolBarButton.getProcessButtonOfTab(gridTab.getAD_Tab_ID(), null);
        for(MToolBarButton mToolbarButton : mToolbarButtons) {
        	Boolean access = MRole.getDefault().getProcessAccess(mToolbarButton.getAD_Process_ID());
        	if (access != null && access.booleanValue()) {
        		ToolbarProcessButton toolbarProcessButton = new ToolbarProcessButton(mToolbarButton, this, windowPanel, windowNo);
        		toolbarProcessButtons.add(toolbarProcessButton);
        	}
        }

        if (toolbarProcessButtons.size() > 0) {
        	int ids[] = MToolBarButtonRestrict.getProcessButtonOfTab(Env.getCtx(), Env.getAD_Role_ID(Env.getCtx()), gridTab.getAD_Tab_ID(), null);
        	if (ids != null && ids.length > 0) {
        		for(int id : ids) {
        			X_AD_ToolBarButton tbt = new X_AD_ToolBarButton(Env.getCtx(), id, null);
        			for(ToolbarProcessButton btn : toolbarProcessButtons) {
        				if (tbt.getComponentName().equals(btn.getColumnName())) {
        					toolbarProcessButtons.remove(btn);
        					break;
        				}
        			}
        		}
        	}
        }
	}

	private Component createSpacer() {
		return new Space();
	}

	@Override
	public void dynamicDisplay (int col)
	{
        if (!gridTab.isOpen())
        {
            return;
        }
        // UI plan (Sir, 1 Jan 2027): the closed named boxes of a testing-page box show the new values in their title
        if (lescoNlGroupsBuilt)
        	LescoTestingPage.refreshPeeks(gridTab.getWindowNo());

        //css animation for slide
        if (form.getSclass() != null && form.getSclass().contains(SLIDE_RIGHT_OUT_CSS)) {
        	Executions.schedule(getDesktop(), e -> {
        		LayoutUtils.removeSclass(SLIDE_RIGHT_OUT_CSS, form);
        		LayoutUtils.addSclass(SLIDE_RIGHT_IN_CSS, form);
        		Executions.schedule(getDesktop(), e1 -> onAfterSlide(e1), new Event("onAfterSlide", form));
        	}, new Event("onAfterSlideRightOut", form));
        } else if (form.getSclass() != null && form.getSclass().contains(SLIDE_LEFT_OUT_CSS)) {
        	Executions.schedule(getDesktop(), e -> {
        		LayoutUtils.removeSclass(SLIDE_LEFT_OUT_CSS, form);
        		LayoutUtils.addSclass(SLIDE_LEFT_IN_CSS, form);
        		Executions.schedule(getDesktop(), e1 -> onAfterSlide(e1), new Event("onAfterSlide", form));
        	}, new Event("onAfterSlideLeftOut", form));
        }

    	List<Group> collapsedGroups = new ArrayList<Group>();
    	for (Group group : allCollapsibleGroups) {
    		if (! group.isOpen())
    			collapsedGroups.add(group);
    	}

        //  Selective
        if (col > 0)
        {
            GridField changedField = gridTab.getField(col);
            String columnName = changedField.getColumnName();
            ArrayList<GridField> dependants = gridTab.getDependantFields(columnName);
            if (logger.isLoggable(Level.CONFIG)) logger.config("(" + gridTab.toString() + ") "
            			+ columnName + " - Dependents=" + dependants.size());
			if ( ! (   dependants.size() > 0
					|| changedField.getCallout().length() > 0
					|| Core.findCallout(gridTab.getTableName(), columnName).size() > 0))
			{
				for (WEditor comp : editors)
				{
					comp.updateStyle();
				}
                return;
            }
        }

        boolean noData = gridTab.getRowCount() == 0;
        if (logger.isLoggable(Level.CONFIG)) logger.config(gridTab.toString() + " - Rows=" + gridTab.getRowCount());

        for (WEditor comp : editors)
        {
            GridField mField = comp.getGridField();
            if (mField != null)
            {
                if (mField.isDisplayed(true))       //  check context
                {
                    if (!comp.isVisible())
                    {
                        comp.setVisible(true);      //  visibility
                    }
                    if (noData)
                    {
                        // MR KeyPunch (AD_Tab_ID 1000008) opens blank - keep the Consumer Number
                        // search box and the Filter button live so the user can still search
                        boolean isFilterUiField = gridTab.getAD_Tab_ID() == MR_KEYPUNCH_BATCH_INFO_TAB_ID
                                && ("Reference".equals(mField.getColumnName()) || "Filter".equals(mField.getColumnName()));
                        comp.setReadWrite(isFilterUiField);
                    }
                    else
                    {
                        boolean rw = mField.isEditable(true);   //  r/w - check Context
                        if (rw && !comp.isReadWrite()) // IDEMPIERE-3421 - if it was read-only the list can contain direct values
                        	mField.refreshLookup();
                        comp.setReadWrite(rw);
                        comp.setMandatory(mField.isMandatory(true));    //  check context
                    	comp.dynamicDisplay();
                    }
                }
                else if (comp.isVisible())
                {
                    comp.setVisible(false);
                }
            }
            comp.updateStyle();
        }   //  all components

        //hide row if all editor within the row is invisible
        List<Component> rows = form.getRows().getChildren();
        for (Component comp : rows)
        {
        	if (comp instanceof Row) {
            	Row row = (Row) comp;
            	boolean visible = false;
            	boolean editorRow = false;
            	for (Component cellComponent : row.getChildren())
            	{
            		Component component = cellComponent.getFirstChild();
					if (isLabelAboveInput() && component instanceof Div div && component.getFirstChild() != null)
						component = div.getFirstChild().getNextSibling();
            		if (editorComps.contains(component))
            		{
            			editorRow = true;
            			// open the group if there is a mandatory unfilled field
            			WEditor editor = editors.get(editorComps.indexOf(component));
            			if (editor != null
            					&& row.getGroup() != null
            					&& ! row.getGroup().isOpen()
            					&& editor.isMandatoryStyle()) {
            				row.getGroup().setOpen(true);
            				if (collapsedGroups.contains(row.getGroup())) {
            					collapsedGroups.remove(row.getGroup());
            				}
            			}
            			if (component.isVisible())
            			{
            				visible = true;
            				break;
            			}
            		}
            	}
            	if (editorRow && (row.isVisible() != visible))
            	{
            		row.setAttribute(Group.GROUP_ROW_VISIBLE_KEY, visible ? "true" : "false");
            		row.setVisible(visible);
            	}
        	}
        }

        //hide row if all editor within the row is invisible in Tabbox grid
        for(Grid tabForm: tabGroupForms) {
            List<Component> tabrows = tabForm.getRows().getChildren();
            for (Component comp : tabrows)
            {
            	if (comp instanceof Row) {
                	Row row = (Row) comp;
                	boolean visible = false;
                	boolean editorRow = false;
                	for (Component cellComponent : row.getChildren())
                	{
                		Component component = cellComponent.getFirstChild();
						if (isLabelAboveInput() && component instanceof Div div)
							component = div.getFirstChild();
                		if (editorComps.contains(component))
                		{
                			editorRow = true;
                			if (component.isVisible())
                			{
                				visible = true;
                				break;
                			}
                		}
                	}
                	if (editorRow && (row.isVisible() != visible))
                	{
                		row.setVisible(visible);
                	}
            	}
            }
        }

        //hide fieldgroup if all editor row within the fieldgroup is invisible
        for(Iterator<Entry<String, List<org.zkoss.zul.Row>>> i = fieldGroupHeaders.entrySet().iterator(); i.hasNext();)
        {
        	Map.Entry<String, List<org.zkoss.zul.Row>> entry = i.next();
        	List<Row> contents = fieldGroupContents.get(entry.getKey());
        	boolean visible = false;
        	for (Row row : contents)
        	{
        		if (row.isVisible())
        		{
        			visible = true;
        			break;
        		}
        	}
        	List<org.zkoss.zul.Row> headers = entry.getValue();
        	for(org.zkoss.zul.Row row : headers)
        	{
        		if (row.isVisible() != visible)
        			row.setVisible(visible);
        	}
        }

        // Check Field Group Tabs and Hide if all rows are invisible
        Tab visibleTab = null;	// Change Selected Tab which will become invisible to another Tab
        boolean isSelectedTabInvisible = false;
        for(Iterator<Entry<String, List<Tab>>> i = fieldGroupTabHeaders.entrySet().iterator(); i.hasNext();)
        {
        	Map.Entry<String, List<Tab>> entry = i.next();
        	List<Row> contents = fieldGroupContents.get(entry.getKey());
        	boolean visible = false;
        	for (Row row : contents)
        	{
        		if (row.isVisible())
        		{
        			visible = true;
        			break;
        		}
        	}
        	List<Tab> tabs = entry.getValue();

        	for(Tab tab : tabs)
        	{
        		if (tab.isVisible() != visible) {
        			if(tab.isSelected() && !visible)
        				isSelectedTabInvisible = true;
        			tab.setVisible(visible);
        		}
        		if(tab.isVisible())
        			visibleTab = tab;
        	}
        }

        if(isSelectedTabInvisible && visibleTab != null) {
    		tabbox.setSelectedTab(visibleTab);
        }
        // collapse the groups closed
        for (Group group : collapsedGroups) {
        	group.setOpen(false);
        }

        if (listPanel.isVisible()) {
        	listPanel.dynamicDisplay(col);
        }

		for (ToolbarProcessButton btn : toolbarProcessButtons) {
			btn.dynamicDisplay();
			btn.readOnlyLogic();
			btn.pressedLogic();
		}

        Events.sendEvent(this, new Event(ON_DYNAMIC_DISPLAY_EVENT, this));
        echoDeferSetSelectedNodeEvent();
        if (logger.isLoggable(Level.CONFIG)) logger.config(gridTab.toString() + " - fini - " + (col<=0 ? "complete" : "seletive"));
    }   //  dynamicDisplay

	/**
	 * Handle after slide event
	 * @param e
	 */
	private void onAfterSlide(Event e) {
		//delay to let animation complete
		try {
			Thread.sleep(500);
		} catch (InterruptedException e1) {}
		LayoutUtils.removeSclass(SLIDE_LEFT_IN_CSS, form);
		LayoutUtils.removeSclass(SLIDE_RIGHT_IN_CSS, form);
	}

	/**
	 * Echo set selected node event for tree
	 */
	private void echoDeferSetSelectedNodeEvent() {
		if (getAttribute(ON_DEFER_SET_SELECTED_NODE_ATTR) == null) {
        	setAttribute(ON_DEFER_SET_SELECTED_NODE_ATTR, Boolean.TRUE);
        	Events.echoEvent(ON_DEFER_SET_SELECTED_NODE, this, null);
        }
	}

    @Override
    public String getDisplayLogic()
    {
        return gridTab.getDisplayLogic();
    }

    @Override
    public String getTitle()
    {
        return gridTab.getName();
    } // getTitle

    @Override
    public String get_ValueAsString(String variableName)
    {
    	return new DefaultEvaluatee(getGridTab(), windowNo, tabNo).get_ValueAsString(Env.getCtx(), variableName);
    } // get_ValueAsString

    @Override
    public int getTabLevel()
    {
        return gridTab.getTabLevel();
    }

    @Override
    public String getTableName()
    {
        return gridTab.getTableName();
    }

    @Override
    public int getRecord_ID()
    {
        return gridTab.getRecord_ID();
    }

    @Override
    public boolean isCurrent()
    {
        return gridTab != null ? gridTab.isCurrent() : false;
    }

    /**
     * Get window number
     * @return windowNo
     */
    @Override
    public int getWindowNo()
    {
        return windowNo;
    }

    /**
     * Retrieve from DB.<br/>
     * Delegate to {@link GridTab#query(boolean)}
     */
    @Override
    public void query()
    {
    	boolean open = gridTab.isOpen();
        gridTab.query(false);
        if (listPanel.isVisible() && !open)
        	gridTab.getTableModel().fireTableDataChanged();
    }

    @Override
    public void query (boolean onlyCurrentRows, int onlyCurrentDays, int maxRows)
    {
    	boolean open = gridTab.isOpen();
        gridTab.query(onlyCurrentRows, onlyCurrentDays, maxRows);
        if (listPanel.isVisible() && !open)
        	gridTab.getTableModel().fireTableDataChanged();
    }

    @Override
	public void resetDetailForNewParentRecord ()
    {
    	boolean open = gridTab.isOpen();
        if (open)
        {
        	gridTab.resetDetailForNewParentRecord();
        }
        else
        {
        	gridTab.setCurrentRow(-1, true);
        }
    }

    @Override
    public GridTab getGridTab()
    {
        return gridTab;
    }

    @Override
    public ADTreePanel getTreePanel()
    {
    	return treePanel;
    }

    /**
     * When tree should be visible
     * @return master, detail or both
     */
    public String getTreeDisplayedOn()
    {
    	return gridTab.getTreeDisplayedOn();
    }

    @Override
    public void refresh()
    {
        gridTab.dataRefresh();
    }

    @Override
    public void activate(boolean activate)
    {
    	if (activate) {
	    	if (getAttribute(ATTR_ON_ACTIVATE_POSTED) != null) {
	    		return;
	    	}

	    	setAttribute(ATTR_ON_ACTIVATE_POSTED, Boolean.TRUE);
    	}

    	activated = activate;
        if (listPanel.isVisible()) {
        	if (activate)
        		listPanel.activate(gridTab);
        	else
        		listPanel.deactivate();
        } else {
        	if (activate) {
        		formContainer.setVisible(activate);
        		// Skip auto-focus while the Consolidated View 3-column grid is active: the
        		// focused editor now lives inside that visible grid, so the browser would
        		// scroll the whole consolidated layout to bring it into view -- jumping to
        		// whichever tab happens to activate last.
        		if (!isMobile() && !isDetailPaneMode() && !isConsolidated3ColActive())
        			focusToFirstEditor();
        	}
        }

        if (gridTab.getRecord_ID() > 0 && gridTab.isTreeTab() && treePanel != null) {
        	echoDeferSetSelectedNodeEvent();
        }

        Event event = new Event(ON_ACTIVATE_EVENT, this, activate);
        Events.postEvent(event);
    }

    @Override
    public void focusToFirstEditor() {
    	focusToFirstEditor(false);
    }

    /**
     * Delegate to {@link #focusToEditor(WEditor, boolean)}
     * @param checkCurrent
     */
    public void focusToFirstEditor(boolean checkCurrent) {
		WEditor toFocus = null;

		if (defaultFocusField != null
				&& defaultFocusField.isVisible() && defaultFocusField.isReadWrite() && defaultFocusField.getComponent().getParent() != null
				&& !(defaultFocusField instanceof WImageEditor)) {
			toFocus = defaultFocusField;
		}
		else
		{
			for (WEditor editor : editors) {
				if (editor.isVisible() && editor.isReadWrite() && editor.getComponent().getParent() != null
					&& !(editor instanceof WImageEditor)) {
					toFocus = editor;
					break;
				}
			}
		}
		if (toFocus != null) {
			focusToEditor(toFocus, checkCurrent);
		}
	}

    @SuppressWarnings("unchecked")
    @Override
	public void onEvent(Event event)
    {
    	if (event.getTarget() == listPanel.getListbox())
    	{
    		Events.sendEvent(this, new Event(ON_TOGGLE_EVENT, this));
    	}
    	else if (treePanel != null && event.getTarget() == treePanel.getTree()) {
    		Treeitem item =  treePanel.getTree().getSelectedItem();
    		if (item != null && item.getValue() != null)
    			navigateTo((DefaultTreeNode<MTreeNode>)item.getValue());
    	}
    	else if (ON_DEFER_SET_SELECTED_NODE.equals(event.getName())) {
    		removeAttribute(ON_DEFER_SET_SELECTED_NODE_ATTR);
    		setSelectedNode();
    	}
    	else if (WPaymentEditor.ON_SAVE_PAYMENT.equals(event.getName())) {
    		windowPanel.onSavePayment();
    	}
    	else if (ON_POST_INIT_EVENT.equals(event.getName())) {
    		if (isDetailVisible() && detailPane.getSelectedADTabpanel() != null) {
    			detailPane.getSelectedADTabpanel().activate(true);
    		}
    	}
    	else if (event.getTarget() instanceof South) {
    		if (detailPane != null) {
    			boolean openEvent = event instanceof OpenEvent;
    			if (openEvent) {
    				OpenEvent oe = (OpenEvent)event;
    				onSouthEvent(oe.isOpen() ? SouthEvent.OPEN : SouthEvent.CLOSE);
    			} else {
    				onSouthEvent(SouthEvent.SLIDE);
    			}
    		}
    	}
    	else if ("onRestoreDetailPane".equals(event.getName())) {
    		onRestoreDetailPane();
    	}
    	else if (event.getName().equals(ON_SAVE_OPEN_PREFERENCE_EVENT)) {
    		Boolean value = (Boolean) event.getData();
    		int windowId = getGridTab().getAD_Window_ID();
    		int adTabId = getGridTab().getAD_Tab_ID();
    		if (windowId > 0 && adTabId > 0) {
    			Query query = new Query(Env.getCtx(), MTable.get(Env.getCtx(), I_AD_Preference.Table_ID), "AD_Window_ID=? AND Attribute=? AND AD_User_ID=? AND AD_Process_ID IS NULL AND PreferenceFor = 'W'", null);
    			int userId = Env.getAD_User_ID(Env.getCtx());
    			MPreference preference = query.setOnlyActiveRecords(true)
    										  .setApplyAccessFilter(true)
    										  .setClient_ID()
    										  .setParameters(windowId, adTabId+"|DetailPane.IsOpen", userId)
    										  .first();
    			if (preference == null || preference.getAD_Preference_ID() <= 0) {
    				preference = new MPreference(Env.getCtx(), 0, null);
    				preference.setAD_Window_ID(windowId);
    				preference.setAD_User_ID(userId);
    				preference.setAttribute(adTabId+"|DetailPane.IsOpen");
    			}
				preference.setValue(value ? "Y" : "N");
    			preference.saveEx();
    			//update current context
    			Env.getCtx().setProperty("P"+windowId+"|"+adTabId+"|DetailPane.IsOpen", value ? "Y" : "N");
    		}
    	}
    }

    /**
     * Set selected tree node for current row (if there's tree)
     */
	public void setSelectedNode() {
		if (gridTab.getRecord_ID() >= 0 && gridTab.isTreeTab() && treePanel != null) {
			setSelectedNode(gridTab.getRecord_ID());
		}
	}

	/**
	 * Handle open/close event of south panel (detail pane)
	 * @param event
	 */
    private void onSouthEvent(SouthEvent event) {
    	if (event == SouthEvent.OPEN || event == SouthEvent.CLOSE) {
    		boolean open = event == SouthEvent.OPEN ? true : false;
    		Events.echoEvent(ON_SAVE_OPEN_PREFERENCE_EVENT, this, open);
    		if (!open)
    			return;
    	}

		if (detailPane.getParent() == null) {
			formContainer.appendSouth(detailPane);
		}

		IADTabpanel tabPanel = detailPane.getSelectedADTabpanel();
    	if (tabPanel != null) {
    		if (!tabPanel.isActivated() || !detailPane.isVisible()) {
    			if (!detailPane.isVisible())
    				detailPane.setVisible(true);
    			tabPanel.activate(true);
    		} else if (tabPanel.getGridView() != null){
    			tabPanel.getGridView().invalidateGridView();
    		}

	    	if (!tabPanel.isGridView()) {
	    		if (detailPane.getSelectedPanel().isToggleToFormView()) {
	    			detailPane.getSelectedPanel().afterToggle();
	    		} else {
	    			tabPanel.switchRowPresentation();
	    		}
	    	}
    	}
    }

    /**
     * Is detail pane open/visible
     * @return true if detail pane is open/visible
     */
    private boolean isOpenDetailPane() {
    	if (isMobile())
    		return false;
    	boolean open = true;
    	int windowId = getGridTab().getAD_Window_ID();
		int adTabId = getGridTab().getAD_Tab_ID();
		if (windowId > 0 && adTabId > 0) {
			String preference = Env.getPreference(Env.getCtx(), windowId, adTabId+"|DetailPane.IsOpen", false);
			if (preference != null && preference.trim().length() > 0) {
				open = "Y".equals(preference);
			}
		}
    	return open;
    }

    /**
     * Get height of detail pane from user preference
     * @return height of detail pane from user preference
     */
    private String heigthDetailPane() {
    	String height = null;
    	int windowId = getGridTab().getAD_Window_ID();
		int adTabId = getGridTab().getAD_Tab_ID();
		if (windowId > 0 && adTabId > 0) {
			height = Env.getPreference(Env.getCtx(), windowId, adTabId+"|DetailPane.Height", false);
		}
    	return height;
    }

    /**
     * Get width of tree panel from user preference
     * @return width of tree panel from user preference (or default if no user preference)
     */
    private String widthTreePanel() {
    	String width = null;
    	int windowId = getGridTab().getAD_Window_ID();
    	int adTabId = getGridTab().getAD_Tab_ID();
    	if (windowId > 0 && adTabId > 0)
    		width = Env.getPreference(Env.getCtx(), windowId, adTabId+"|TreePanel.Width", false);
    	return Util.isEmpty(width) ? DEFAULT_PANEL_WIDTH : width;
    }

    /**
     * Navigate to a tree node
     * @param value
     */
    private void navigateTo(DefaultTreeNode<MTreeNode> value) {
    	MTreeNode treeNode = value.getData();
    	//  We Have a TreeNode
		int nodeID = treeNode.getNode_ID();

		//  Search all rows for mode id
		int size = gridTab.getRowCount();
		int row = -1;
		for (int i = 0; i < size; i++)
		{
			if (gridTab.getKeyID(i) == nodeID)
			{
				row = i;
				break;
			}
		}
		if (row == -1)
		{
			if (nodeID > 0 && logger.isLoggable(Level.WARNING))
				logger.log(Level.WARNING, "Tab does not have ID with Node_ID=" + nodeID);
			if (gridTab.getCurrentRow() >= 0)
			{
				gridTab.setCurrentRow(gridTab.getCurrentRow(), true);
			}
			throw new AdempiereException(Msg.getMsg(Env.getCtx(),"RecordIsNotInCurrentSearch"));
		}

		windowPanel.onTreeNavigate(gridTab, row);
	}

    @Override
	public void dataStatusChanged(DataStatusEvent e)
    {
    	//ignore background event
    	if (Executions.getCurrent() == null || e.isInitEdit()) return;

        int col = e.getChangedColumn();
        if (logger.isLoggable(Level.CONFIG)) logger.config("(" + gridTab + ") Col=" + col + ": " + e.toString());

        //  Process Callout
        GridField mField = gridTab.getField(col);
        if (mField != null
            && (mField.getCallout().length() > 0
            		|| (Core.findCallout(gridTab.getTableName(), mField.getColumnName())).size()>0
            		|| gridTab.hasDependants(mField.getColumnName())))
        {
	        // IDEMPIERE-4106 Refresh the list (lookup) on dependant fields was moved inside processFieldChange->processDependencies
            String msg = gridTab.processFieldChange(mField);     //  Dependencies & Callout
            if (msg.length() > 0)
            {
                Dialog.error(windowNo, msg);
            }
        }

        //update UI state
        if (!uiCreated)
        	createUI();
        dynamicDisplay(col);

        //sync tree
        if (treePanel != null)
        {
        	if (getTreeDisplayedOn().equals(MTab.TREEDISPLAYEDON_MasterTab))
        		treePanel.getParent().setVisible(!isDetailPaneMode());
        	else if (getTreeDisplayedOn().equals(MTab.TREEDISPLAYEDON_DetailTab))
        		treePanel.getParent().setVisible(isDetailPaneMode());

        	if ("Deleted".equalsIgnoreCase(e.getAD_Message()))
        	{
        		if (e.Record_ID != null && e.Record_ID instanceof Integer && ((Integer)e.Record_ID != gridTab.getRecord_ID()))
        			deleteNode((Integer)e.Record_ID);
        		else
        			setSelectedNode(gridTab.getRecord_ID());
        	}
        	else if (!e.isInserting())
        	{
        		boolean refresh=true;
        		Treeitem item = treePanel.getTree().getSelectedItem();
        		SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();
        		if (item != null && item.getValue() != null)
        		{
        			@SuppressWarnings("unchecked")
					MTreeNode treeNode = ((DefaultTreeNode<MTreeNode>) item.getValue()).getData();
            		if (treeNode.getNode_ID() == gridTab.getRecord_ID()){
            			setSelectedNode(gridTab.getRecord_ID());
            			refresh = false;
            		}
				}
        		// Remove the node if driven by value; will be re-added right after
           		if ("Saved".equals(e.getAD_Message()) && model.find(null, gridTab.getRecord_ID())!=null && isTreeDrivenByValue())
        			model.removeNode(model.find(null, gridTab.getRecord_ID()));
        		if ("Saved".equals(e.getAD_Message()) && model.find(null, gridTab.getRecord_ID())==null)
        		{
					addNewNode();
        			if (isTreeDrivenByValue())
        				treePanel.prepareForRefresh();
				}

        		if ("Saved".equals(e.getAD_Message()) && model.find(null, gridTab.getRecord_ID()) != null && !isTreeDrivenByValue())
        		{
        			DefaultTreeNode<Object> treeNode = model.find(null, gridTab.getRecord_ID());
        			if (treeNode != null) { //
        				MTreeNode data = (MTreeNode) treeNode.getData();

        				String label = (isValueDisplayed() ? (gridTab.getValue("Value").toString() + " - ") : "") + gridTab.get_ValueAsString("Name");
        				if (!data.getName().equals(label)) {
        					data.setName(label);
        					treeNode.setData(data);
        				}
        			}
				}

        		if (refresh)
        		{
        			int AD_Tree_ID = Env.getContextAsInt (Env.getCtx(), getWindowNo(), "AD_Tree_ID", true);

    				if (AD_Tree_ID != 0)
    				{
            			if (treePanel.initTree(AD_Tree_ID, windowNo))
            				echoDeferSetSelectedNodeEvent();
            			else
            				setSelectedNode(gridTab.getRecord_ID());

            		}
    				else
    				{
    					AD_Tree_ID = MTree.getDefaultAD_Tree_ID (Env.getAD_Client_ID(Env.getCtx()), gridTab.getKeyColumnName());
        				treePanel.prepareForRefresh();
            			int linkColId = MTree.get(Env.getCtx(), AD_Tree_ID, null).getParent_Column_ID();
            			String linkColName = null;
            			int linkID = 0;
            			if (linkColId > 0) {
            				linkColName = MColumn.getColumnName(Env.getCtx(), linkColId);
            				linkID = Env.getContextAsInt(Env.getCtx(), windowNo, linkColName, true);
            			}
            			if (treePanel.initTree(AD_Tree_ID, windowNo, linkColName, linkID))
            				echoDeferSetSelectedNodeEvent();
            			else
            				setSelectedNode(gridTab.getRecord_ID());
    				}

				}

        	} else if (e.isInserting() && gridTab.getRecord_ID() < 0 && gridTab.getTabLevel() > 0
        			&& gridTab.getParentTab() != null && gridTab.getParentTab().getValue("AD_Tree_ID") != null)
        	{
    			int AD_Tree_ID = Integer.parseInt(gridTab.getParentTab().getValue("AD_Tree_ID").toString());
    			treePanel.initTree(AD_Tree_ID, windowNo);
    		}
        }

        //update list view
        if (listPanel.isVisible()) {
        	listPanel.updateListIndex();
        	listPanel.dynamicDisplay(col);
        	if (GridTable.DATA_REFRESH_MESSAGE.equals(e.getAD_Message()) ||
        		"Sorted".equals(e.getAD_Message())) {
        		listPanel.invalidateGridView();
        	}
        }
    }

    /**
     * Delete tree node by recordId
     * @param recordId
     */
    private void deleteNode(int recordId) {
		if (recordId <= 0) return;

		SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();

		if (treePanel.getTree().getSelectedItem() != null) {
			DefaultTreeNode<Object> treeNode =  treePanel.getTree().getSelectedItem().getValue();
			MTreeNode data = (MTreeNode) treeNode.getData();
			if (data.getNode_ID() == recordId) {
				model.removeNode(treeNode);
				return;
			}
		}

		DefaultTreeNode<Object> treeNode = model.find(null, recordId);
		if (treeNode != null) {
			model.removeNode(treeNode);
		}
	}

    /**
     * Add new tree node for current row
     */
	private void addNewNode() {
    	if (gridTab.getRecord_ID() > 0) {
	    	String name = (String)gridTab.getValue("Name");
			String description = (String)gridTab.getValue("Description");
			boolean summary = gridTab.getValueAsBoolean("IsSummary");
			String imageIndicator = (String)gridTab.getValue("Action");  //  Menu - Action
			//
			SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();
			DefaultTreeNode<Object> treeNode = model.getRoot();
			MTreeNode root = (MTreeNode) treeNode.getData();

			int parentID = root.getNode_ID();
			DefaultTreeNode<Object> parentNode = null;
			if (isTreeDrivenByValue()) {
				String value = gridTab.getValue("Value").toString();
				parentID = PO.retrieveIdOfParentValue(value, getTableName(), Env.getAD_Client_ID(Env.getCtx()), null);
				parentNode = model.find(treeNode, parentID);
				if (isValueDisplayed()) {
					name = value + " - " + name;
				}
			}
			MTreeNode node = new MTreeNode (gridTab.getRecord_ID(), 0, name, description,
					parentID, summary, imageIndicator, false, null);
			DefaultTreeNode<Object> newNode = new DefaultTreeNode<Object>(node);

			if (isTreeDrivenByValue() && parentNode != null) {
				model.addNode(parentNode, newNode, 0);
			} else {
				model.addNode(newNode);
			}

			int[] path = model.getPath(newNode);
			Treeitem ti = treePanel.getTree().renderItemByPath(path);
			treePanel.getTree().setSelectedItem(ti);
    	}
	}

	/**
	 * Set selected tree node by recordId
	 * @param recordId
	 */
	private void setSelectedNode(int recordId) {
		if (recordId <= 0) return;

		//force on init render
		if (TreeUtils.isOnInitRenderPosted(treePanel.getTree()) || treePanel.getTree().getTreechildren() == null
			|| treePanel.getTree().getTreechildren().getItemCount() == 0) {
			treePanel.getTree().onInitRender();
		}

		SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();
		if (treePanel.getTree().getSelectedItem() != null) {
			Treeitem treeItem = treePanel.getTree().getSelectedItem();
			if (!treeItem.isLoaded()){
				return;
			}

			DefaultTreeNode<Object> treeNode = treeItem.getValue();

			MTreeNode data = (MTreeNode) treeNode.getData();
			if (data.getNode_ID() == recordId) {
				int[] path = model.getPath(treeNode);
				Treeitem ti = treePanel.getTree().renderItemByPath(path);
				if (ti.getPage() == null) {
					echoDeferSetSelectedNodeEvent();
				}

				boolean changed = false;
				if (isValueDisplayed()) {
					String value = (String) gridTab.getValue("Value");
					String name = (String) gridTab.getValue("Name");
					String full = value + " - " + name;

					if (full != null && !full.equals(data.getName())) {
						data.setName(full);
						changed = true;
					}
				} else if (Env.isBaseLanguage(Env.getCtx(), "AD_Menu")) {
					String name = (String) gridTab.getValue("Name");
					if (name != null && !name.equals(data.getName())) {
						data.setName(name);
						changed = true;
					}
				}

				Object summaryobj = gridTab.getValue("IsSummary");
				boolean summary = false;
				if (summaryobj != null) {
					if (summaryobj instanceof Boolean) {
						summary = ((Boolean)summaryobj).booleanValue();
					} else {
						summary = "Y".equals(summaryobj.toString());
					}
				}
				if (summary != data.isSummary()) {
					data.setSummary(summary);
					changed = true;
				}

				if (changed) {
					treeNode.setData(data);
				}

				return;
			}
		}

		DefaultTreeNode<Object> treeNode = model.find(null, recordId);
		if (treeNode != null) {
			int[] path = model.getPath(treeNode);
			Treeitem ti = treePanel.getTree().renderItemByPath(path);
			treePanel.getTree().selectItem(ti);
		} else {
			addNewNode();
		}
	}

	@Override
	public void switchRowPresentation() {
		if (form.isVisible()) {
			form.setVisible(false);
			((HtmlBasedComponent)form.getParent()).setStyle("");
		} else {
			form.setVisible(true);
			((HtmlBasedComponent)form.getParent()).setStyle("overflow-y: visible;");
		}

		setGroupTabboxVisibility();

		listPanel.setVisible(!form.isVisible());
		if (listPanel.isVisible()) {
			listPanel.refresh(gridTab);
			listPanel.scrollToCurrentRow();
			listPanel.invalidate();
		} else {
			listPanel.deactivate();
		}

		Events.sendEvent(this, new Event(ON_SWITCH_VIEW_EVENT, this));
	}



    /**
     * After Find window closes switch to grid view if configured
     * @return void
     */
    public void onAfterFind() {

 		if(!isGridView()) {

 			String userPreference = Env.getContext(Env.getCtx(), MUserPreference.COLUMNNAME_ViewFindResult);

 			// User preference "View find result" has priority, if "Always In Grid" is set
 			if( userPreference.equals(MUserPreference.VIEWFINDRESULT_AlwaysInGridView) ) {
 				switchRowPresentation();
 			}

 			// If User preference "View find result" is set to "According To Threshold"
 			else if(
 				userPreference.equals(MUserPreference.VIEWFINDRESULT_AccordingToThreshold) &&
 				this.getGridTab().getRowCount() >= Env.getContextAsInt(Env.getCtx(), MUserPreference.COLUMNNAME_GridAfterFindThreshold)
 			) {
 				switchRowPresentation();
 			}

 			// If user preference for View is set to "Default" we will check ZK_GRID_AFTER_FIND system configuration
 			else if( MSysConfig.getBooleanValue(MSysConfig.ZK_GRID_AFTER_FIND, false, Env.getAD_Client_ID(Env.getCtx())) ) {
 				switchRowPresentation();
 			}

 			// Last, fallback to default behavior - "Is single row" option for specific tab
 			else if( !gridTab.isSingleRow() ) {
 				switchRowPresentation();
 			}

		}

    }

	/**
	 * Listener for zoom event
	 */
	static class ZoomListener implements EventListener<Event> {

		private IZoomableEditor zoomableEditor;

		ZoomListener(IZoomableEditor editor) {
			zoomableEditor = editor;
		}

		public void onEvent(Event event) throws Exception {
			if (Events.ON_CLICK.equals(event.getName())) {
				zoomableEditor.actionZoom();
			}

		}

	}

	/**
	 * @see IADTabpanel#afterSave(boolean)
	 */
	@Override
	public void afterSave(boolean onSaveEvent) {
	}

	@Override
	public void focus() {
		if (form.isVisible() && !isMobile())
			this.focusToFirstEditor(true);
		else
			listPanel.focus();
	}

	/**
	 * Set field focus by column name
	 * @param columnName
	 */
	public void setFocusToField(String columnName) {
		if (formContainer.isVisible()) {
			for (WEditor editor : editors) {
				if (columnName.equals(editor.getColumnName())) {
					Clients.response(new AuFocus(editor.getComponent()));
					break;
				}
			}
		} else {
			listPanel.setFocusToField(columnName);
		}
	}

	/**
	 * @see IADTabpanel#onEnterKey()
	 */
	@Override
	public boolean onEnterKey() {
		if (listPanel.isVisible()) {
			return listPanel.onEnterKey();
		}
		return false;
	}

	@Override
	public boolean isGridView() {
		return listPanel.isVisible();
	}

	/** 2026-07-06
	 * Ahmad Raza: Enforces read-only mode on all of this tab's editors and its grid widget
	 * when entering Consolidated View (readOnly=true), and restores editability when leaving
	 * (readOnly=false). In Consolidated View only the header tab's record is the focus of
	 * editing; all child-tab panels are read-only to prevent accidental changes while
	 * scrolling through the stacked overview.
	 * Called from {@link CompositeADTabbox} on tab activation and from
	 * {@link DetailPane#setConsolidatedMode(boolean, IADTabpanel)} on entry/exit.
	 * @param readOnly true to lock all editors, false to restore their normal editable state
	 */
	public void setConsolidatedReadOnly(boolean readOnly) {
		if (readOnly) {
			org.zkoss.zk.ui.util.Clients.response("consolidated-form-style",
				new org.zkoss.zk.au.out.AuScript(
					"var s = document.getElementById('z-consolidated-form-style');" +
					"if (!s) { s = document.createElement('style'); s.id = 'z-consolidated-form-style'; document.head.appendChild(s); }" +
					"s.textContent = '.z-consolidated-readonly .z-row," +
					"  .z-consolidated-readonly .z-row-selected," +
					"  .z-consolidated-readonly .z-row-over {" +
					"    background-color: white !important; background-image: none !important; }';"));
			org.adempiere.webui.LayoutUtils.addSclass("z-consolidated-readonly", this);
		} else {
			org.adempiere.webui.LayoutUtils.removeSclass("z-consolidated-readonly", this);
		}
	}

	@Override
	public GridView getGridView() {
		return listPanel;
	}


	@Override
	public boolean isActivated() {
		return activated;
	}

	@Override
	public void setDetailPaneMode(boolean detailPaneMode) {
		if (this.detailPaneMode != detailPaneMode) {
			this.detailPaneMode = detailPaneMode;
			if (detailPaneMode) {
				detachDetailPane();
			} else {
				attachDetailPane();
			}
			ZKUpdateUtil.setVflex(this, "true");
			listPanel.setDetailPaneMode(detailPaneMode, gridTab);
		}
	}

	/**
	 * Show detail pane
	 */
	private void attachDetailPane() {
		if (formContainer.getSouth() != null) {
			formContainer.getSouth().setVisible(true);
			if (formContainer.getSouth().isOpen()) {
				if (detailPane != null) {
					if (detailPane.getParent() != formContainer.getSouth())
						formContainer.appendSouth(detailPane);
					else
						detailPane.setVisible(true);
				}
			}
		}
	}

	/**
	 * Hide detail pane
	 */
	private void detachDetailPane() {
		if (formContainer.getSouth() != null) {
			formContainer.getSouth().setVisible(false);
			if (detailPane != null && detailPane.getParent() != null) {
				detailPane.setVisible(false);
			}
		}
	}

	@Override
	public List<Button> getToolbarButtons() {
		List<Button> buttonList = new ArrayList<Button>();
		for(WButtonEditor editor : toolbarButtonEditors) {
			if (editor.getComponent() != null
					&& editor.getComponent().isVisible()) {
				buttonList.add(editor.getComponent());
			}
		}

		for(ToolbarProcessButton processButton : toolbarProcessButtons) {
			if (processButton.getButton().isVisible()) {
				buttonList.add(processButton.getButton());
			}
		}
		return buttonList;
	}

	@Override
	public boolean needSave(boolean rowChange, boolean onlyRealChange) {
		return getGridTab().needSave(rowChange, onlyRealChange);
	}

	@Override
	public boolean dataSave(boolean onSaveEvent) {
		return getGridTab().dataSave(onSaveEvent);
	}

	@Override
	public boolean isDetailPaneMode() {
		return this.detailPaneMode;
	}

	@Override
	public void setTabNo(int tabNo) {
		this.tabNo = tabNo;
	}

	@Override
	public int getTabNo() {
		return tabNo;
	}

	/**
	 * Activate selected detail tab if it is visible
	 */
	public void activateDetailIfVisible() {
		if (isDetailVisible()) {
			IADTabpanel tabPanel = detailPane.getSelectedADTabpanel();
	    	if (tabPanel != null && !tabPanel.isActivated()) {
		    	tabPanel.activate(true);
		    	if (!tabPanel.isGridView()) {
		    		tabPanel.switchRowPresentation();
		    	}
	    	} else if (tabPanel != null && !tabPanel.getGridTab().isCurrent()) {
	    		tabPanel.activate(true);
	    	} else if (tabPanel != null && tabPanel.isGridView()) {
	    		//ensure row indicator is not lost
    			RowRenderer<Object[]> renderer = tabPanel.getGridView().getListbox().getRowRenderer();
    			GridTabRowRenderer gtr = (GridTabRowRenderer)renderer;
    			org.zkoss.zul.Row row = gtr.getCurrentRow();
    			if (row != null)
    				gtr.setCurrentRow(row);
	    	}
		}
	}

	@Override
	public boolean isDetailVisible() {
		if (formContainer.getSouth() == null || !formContainer.getSouth().isVisible()
			|| !formContainer.getSouth().isOpen()) {
			return false;
		}

		return detailPane != null;
	}

	/**
	 * Is selected header tab has one or more detail tab
	 * @return true if selected tab has one or more detail/child tab
	 */
	public boolean hasDetailTabs() {
		if (formContainer.getSouth() == null || !formContainer.getSouth().isVisible()) {
			return false;
		}

		return detailPane != null && detailPane.getTabcount() > 0;
	}

	/**
	 * Set focus to next readwrite editor from ref
	 * @param ref
	 */
	@Override
	public void focusToNextEditor(WEditor ref) {
		boolean found = false;
		for (WEditor editor : editors) {
			if (editor == ref) {
				found = true;
				continue;
			}
			if (found) {
				if (editor.isVisible() && editor.isReadWrite()
					// note, no auto focus on next button - if interested in
					// focusing next button must implement to check if the button
					// is just showin in toolbar, just focus on window fields must be auto focused
					&& ! (editor instanceof WButtonEditor)) {
					focusToEditor(editor, false);
					break;
				}
			}
		}
	}

	/**
	 * Set focus to editor
	 * @param toFocus
	 * @param checkCurrent true to check if form currently has focus (using zk.currentFocus)
	 */
	protected void focusToEditor(WEditor toFocus, boolean checkCurrent) {
		Component c = toFocus.getComponent();
		if (c instanceof EditorBox) {
			c = ((EditorBox)c).getTextbox();
		} else if (c instanceof NumberBox) {
			c = ((NumberBox)c).getDecimalbox();
		} else if (c instanceof Urlbox) {
			c = ((Urlbox)c).getTextbox();
		}
		if (!checkCurrent) {
			((HtmlBasedComponent)c).focus();
		} else {
			StringBuilder script = new StringBuilder("(function(){let b=true;try{if (zk.currentFocus) {");
			script.append("let p=zk.Widget.$('#").append(formContainer.getCenter().getUuid()).append("');");
			script.append("if (zUtl.isAncestor(p, zk.currentFocus)) {");
			script.append("b=false;}}}catch(error){}");
			script.append("if(b){let w=zk.Widget.$('#").append(c.getUuid()).append("');w.focus(0);}");
			script.append("})()");
			Clients.response(new AuScript(script.toString()));
		}
	}

	@Override
	public void setParent(Component parent) {
		super.setParent(parent);
		if (parent != null) {
			listPanel.onADTabPanelParentChanged();
			if (ClientInfo.isMobile())
				setupFormSwipeListener(form);
		}
	}

	/**
	 * Is tree order by value
	 * @return true if tree is order by value
	 */
	private boolean isTreeDrivenByValue() {
		SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();
		boolean retValue = false;
		retValue = model.isTreeDrivenByValue();
		return retValue;
	}

	/**
	 * Is value shown in tree
	 * @return true if value is shown in tree
	 */
	private boolean isValueDisplayed() {
		SimpleTreeModel model = (SimpleTreeModel)(TreeModel<?>) treePanel.getTree().getModel();
		boolean retValue = false;
		retValue = model.isValueDisplayed();
		return retValue;
	}

	@Override
	public void onPageDetached(Page page) {
		if (formContainer.getSouth() != null) {
			if (formContainer.getSouth().isVisible() && formContainer.getSouth().isOpen()) {
				String height = formContainer.getSouth().getHeight();
				if (! Util.isEmpty(height))
					savePreference("DetailPane.Height", height);
			}
		}
		if (treePanel != null && formContainer.getWest() != null) {
			if (formContainer.getWest().isVisible() && formContainer.getWest().isOpen()) {
				String width = formContainer.getWest().getWidth();
				if (! Util.isEmpty(width))
					savePreference("TreePanel.Width", width);
			}
		}
		for(WEditor editor : editors) {
			editor.getComponent().setWidgetListener("onFocus", null);
		}
		super.onPageDetached(page);
	}

	/**
	 * Save user preference for this AD Window
	 * @param attribute
	 * @param value
	 */
	protected void savePreference(String attribute, String value)
	{
		int windowId = getGridTab().getAD_Window_ID();
		int adTabId = getGridTab().getAD_Tab_ID();
		if (windowId > 0 && adTabId > 0) {
			Query query = new Query(Env.getCtx(), MTable.get(Env.getCtx(), I_AD_Preference.Table_ID), "AD_Window_ID=? AND Attribute=? AND AD_User_ID=? AND AD_Process_ID IS NULL AND PreferenceFor = 'W'", null);
			int userId = Env.getAD_User_ID(Env.getCtx());
			MPreference preference = query.setOnlyActiveRecords(true)
					.setApplyAccessFilter(true)
					.setClient_ID()
					.setParameters(windowId, adTabId+"|"+attribute, userId)
					.first();
			if (preference == null || preference.getAD_Preference_ID() <= 0) {
				preference = new MPreference(Env.getCtx(), 0, null);
				preference.setAD_Window_ID(windowId);
				preference.setAD_User_ID(userId);
				preference.setAttribute(adTabId+"|"+attribute);
			}
			preference.setValue(value);
			preference.saveEx();
			//update current context
			Env.getCtx().setProperty("P"+windowId+"|"+adTabId+"|"+attribute, value);
		}
	}

	/**
	 * handle client info event
	 */
	protected void onClientInfo() {
		if (!uiCreated || gridTab == null) return;
		int numCols=gridTab.getNumColumns();
    	if (numCols <= 0) {
    		numCols=6;
    	}

    	if (ClientInfo.maxWidth(ClientInfo.EXTRA_SMALL_WIDTH-1)) {
    		if (numCols > 3) {
    			numCols=3;
    		}
    	} else if (ClientInfo.maxWidth(ClientInfo.MEDIUM_WIDTH-1)) {
    		if (numCols > 6) {
    			numCols=6;
    		}
    	}
		if (numCols > 0 && numCols != numberOfFormColumns) {
			createUI(true);
			dynamicDisplay(0);
		}
	};

	/**
	 * Is client using mobile browser
	 * @return true if client is mobile
	 */
	protected boolean isMobile() {
		return ClientInfo.isMobile();
	}

	@Override
	public void editorTraverse(Callback<WEditor> editorTaverseCallback) {
		editorTraverse(editorTaverseCallback, editors);
	}

	@Override
	public boolean isEnableQuickFormButton()
	{
		boolean hasQuickForm = false;
		int tabID = getGridTab().getAD_Tab_ID();

		if (quickFormCache.containsKey(tabID))
		{
			hasQuickForm = quickFormCache.get(tabID);
		}
		else if (getGridTab() != null)
		{
			for (GridField field : getGridTab().getFields())
			{
				if (field.isQuickForm())
				{
					hasQuickForm = true;
					break;
				}
			}
			quickFormCache.put(tabID, hasQuickForm);
		}

		return hasQuickForm;
	}

	/**
	 * Set Visibility for {@link #tabbox} based on {@link #form} Visibility and whether {@link #tabbox} is empty
	 */
	private void setGroupTabboxVisibility() {
		boolean isGroupTabVisible = false;
		if(tabbox.getChildren() != null && tabbox.getChildren().size() > 0) {
			isGroupTabVisible = form.isVisible();
		}
		tabbox.setVisible(isGroupTabVisible);
	}

	@Override
	public boolean isEnableCustomizeButton()
	{
		return isGridView();
	}

	@Override
	public void updateToolbar(ADWindowToolbar toolbar)
	{

	}

	@Override
	public void updateDetailToolbar(Toolbar toolbar)
	{

	}

	/**
	 * Get parent AD window
	 * @return {@link AbstractADWindowContent}
	 */
	public AbstractADWindowContent getADWindowContent()
	{
		return windowPanel;
	}

	/**
	 * Return the Vlayout (class "adtab-form") that lives in the Center of formContainer.
	 * Used by consolidated view to move the header-tab form content into the stacked panel.
	 * Returns null for tree tabs (they use a West+Center layout without a standalone form div).
	 */
	public org.zkoss.zk.ui.Component getFormContentDiv() {
		if (formContainer == null) return null;
		org.zkoss.zul.Center center = formContainer.getCenter();
		if (center == null) return null;
		return center.getFirstChild();
	}

	/**2026-07-06
	 * Ahmad Raza: Re-attaches a form-content div that was moved into the Consolidated View
	 * Vlayout back into the Center region of {@link #formContainer}, restoring the normal
	 * Tab View layout. Called by {@link DetailPane#setConsolidatedMode(boolean, IADTabpanel)}
	 * for both the header tab and each Single Row Layout child tab on exit.
	 * @param div the form-content div to restore
	 */
	public void restoreFormContentDiv(org.zkoss.zk.ui.Component div) {
		if (formContainer == null || div == null) return;
		org.zkoss.zul.Center center = formContainer.getCenter();
		if (center == null) return;
		center.insertBefore(div, center.getFirstChild());
	}
	// 2026-07-06
	// ── Ahmad Raza: Consolidated View state fields ──────────────────────────────────────────
	// These fields are all null/empty when Tab View is active and are populated only while
	// Consolidated View is showing. They are the source of truth for the exit/restore path.

	// 2026-07-06
	/** Ahmad Raza: 3-column CSS-grid Div built for Consolidated View (Single Row tabs only); null when Tab View is active. */
	private Div consolidatedGrid;

	/** 2026-07-06
	 * Ahmad Raza: Returns true while this tab's Consolidated View 3-column grid is active.
	 * Used by {@link CompositeADTabbox} to skip its normal form/grid-view reconciliation,
	 * which has no knowledge of this alternate grid and would otherwise flip the normal form
	 * back to visible alongside it on tab activation.
	 */
	public boolean isConsolidated3ColActive() {
		return consolidatedGrid != null;
	}

	/** 2026-07-06
	 * Ahmad Raza: Accumulator for every component moved out of the normal ZK form into the
	 * consolidated grid. Each entry is produced by {@link #captureAndMoveUnit} and consumed
	 * by {@link #restoreUnit} (iterated in reverse) when exiting Consolidated View.
	 * Format: {component, originalParent, originalStyle, originalId, originalHflex, originalWidth}.
	 */
	private List<Object[]> consolidatedUnits;

	/** 2026-07-06
	 * Ahmad Raza: Siblings of {@link #form} (e.g. the empty field-group tabbox) that were
	 * visible before entering Consolidated View and were hidden to prevent blank space above
	 * the consolidated grid. Re-shown on exit.
	 */
	private List<HtmlBasedComponent> consolidatedHiddenSiblings;

	/** 2026-07-06
	 * Ahmad Raza: The inline style of {@link #form}'s parent div before Consolidated View
	 * overrode it. Restored verbatim on exit so Tab View looks exactly as it did before.
	 */
	private String consolidatedFormParentOriginalStyle;
	// ─────────────────────────────────────────────────────────────────────────────────────────

	/** 2026-07-06
	 * Ahmad Raza: Captures a component's current position and styling, then moves it to the
	 * consolidated grid container with an optional temporary style override.
	 * <p>
	 * The component's id (e.g. "AD_Client_ID", assigned once at field creation) is cleared
	 * while relocated so that multiple fields from different child tabs can coexist under the
	 * shared header ADTabpanel IdSpace without id collisions.
	 * </p>
	 * @param unit           the component to capture and move
	 * @param temporaryStyle the inline style to apply in the consolidated grid, or null to keep existing
	 * @return array: {component, originalParent, originalStyle, originalId, originalHflex, originalWidth}
	 */
	private Object[] captureAndMoveUnit(Component unit, String temporaryStyle) {
		Component originalParent = unit.getParent();
		String originalStyle = unit instanceof HtmlBasedComponent ? ((HtmlBasedComponent) unit).getStyle() : null;
		String originalHflex = unit instanceof HtmlBasedComponent ? ((HtmlBasedComponent) unit).getHflex() : null;
		String originalWidth = unit instanceof HtmlBasedComponent ? ((HtmlBasedComponent) unit).getWidth() : null;
		String originalId = unit.getId();
		unit.detach();
		if (originalId != null && !originalId.isEmpty())
			unit.setId(null);
		if (temporaryStyle != null && unit instanceof HtmlBasedComponent)
			((HtmlBasedComponent) unit).setStyle(temporaryStyle);
		return new Object[] { unit, originalParent, originalStyle, originalId, originalHflex, originalWidth };
	}

	/** 2026-07-06
	 * Ahmad Raza: Reverses a single {@link #captureAndMoveUnit} call.
	 * Detaches the component from wherever it currently sits (the consolidated grid),
	 * restores its original inline style, hflex, width, and id, then re-attaches it to
	 * its original parent inside the normal ZK form. Called in reverse iteration order
	 * over {@link #consolidatedUnits} so the DOM order inside the form is reconstructed
	 * exactly as it was before Consolidated View was entered.
	 */
	private void restoreUnit(Object[] captured) {
		Component unit = (Component) captured[0];
		Component originalParent = (Component) captured[1];
		String originalStyle = (String) captured[2];
		String originalId = (String) captured[3];
		String originalHflex = (String) captured[4];
		String originalWidth = (String) captured[5];
		unit.detach();
		if (unit instanceof HtmlBasedComponent) {
			((HtmlBasedComponent) unit).setStyle(originalStyle);
			((HtmlBasedComponent) unit).setHflex(originalHflex);
			((HtmlBasedComponent) unit).setWidth(originalWidth);
		}
		if (originalId != null && !originalId.isEmpty())
			unit.setId(originalId);
		originalParent.appendChild(unit);
	}

	/** LESCO: AD_SysConfig key, comma separated AD_Window_IDs with the LESCO Consolidated View look (UI settings phase):
	 *  buttons side by side, sections in bordered boxes with their field-group title */
	public static final String LESCO_CV_UI_WINDOWS = "LESCO_CV_UI_WINDOWS";
	/** LESCO UI 17: default of {@link #LESCO_CV_UI_WINDOWS}: "*" = every window (was "1000376,229" Customer Services
	 *  Panel + Window UI Customization); a window is taken out with Window UI Customization "Border Layout" = No */
	private static final String LESCO_CV_UI_WINDOWS_DEFAULT = "*";
	/** LESCO UI 4: AD_SysConfig key, comma separated AD_Window_IDs whose Consolidated View sections are titled with the
	 *  tab name (instead of the first field group) and show every field group as a sub-title inside the section */
	public static final String LESCO_CV_TAB_TITLE_WINDOWS = "LESCO_CV_TAB_TITLE_WINDOWS";
	/** LESCO UI 4: default of {@link #LESCO_CV_TAB_TITLE_WINDOWS}: 229 Window UI Customization */
	private static final String LESCO_CV_TAB_TITLE_WINDOWS_DEFAULT = "229";
	/**
	 * LESCO UI 15 compact buttons: smallest width of a button in a button row (the width otherwise fits the label;
	 * replaces the old fixed 160px / at most 6 per line, see backup ADTabpanel_before_ui15.java)
	 */
	private static final String LESCO_BUTTON_MIN_WIDTH = "110px";
	/** LESCO: bordered box of one Consolidated View section */
	public static final String LESCO_CV_SECTION_STYLE = "border: 1px solid #c9d4e2; border-radius: 4px; "
			+ "margin: 6px 12px; box-sizing: border-box; ";

	/** LESCO: true if the window is listed in AD_SysConfig {@link #LESCO_CV_UI_WINDOWS} */
	public static boolean isLescoUIWindow(int AD_Window_ID) {
		// LESCO UI 5: Window UI Customization "Border Layout" Yes / No wins; empty = the System Config list
		String borderLayout = lescoWindowSetting(AD_Window_ID, "LESCO_UI_BorderLayout");
		if (borderLayout != null)
			return "Y".equals(borderLayout);
		return isLescoWindowListed(LESCO_CV_UI_WINDOWS, LESCO_CV_UI_WINDOWS_DEFAULT, AD_Window_ID);
	}

	/**
	 * LESCO UI 5: a window-level setting of the Window UI Customization (AD_UserDef_Win) that matches the current
	 * login (client / role / user / language), e.g. LESCO_UI_BorderLayout, LESCO_UI_OpenNewTab.
	 * @return "Y" / "N" / text, or null if no customization row or the value is empty
	 */
	public static String lescoWindowSetting(int AD_Window_ID, String column) {
		if (AD_Window_ID <= 0)
			return null;
		return lescoUDString(org.compiere.model.MUserDefWin.getBestMatch(Env.getCtx(), AD_Window_ID), column);
	}

	/** LESCO: true if the window is in the comma separated AD_Window_ID list of the AD_SysConfig key */
	private static boolean isLescoWindowListed(String sysConfigKey, String defaultList, int AD_Window_ID) {
		String list = org.compiere.model.MSysConfig.getValue(sysConfigKey, defaultList,
				Env.getAD_Client_ID(Env.getCtx()));
		String windowId = String.valueOf(AD_Window_ID);
		for (String id : list.split(",")) {
			// LESCO UI 17: "*" = every window
			if (id.trim().equals(windowId) || id.trim().equals("*"))
				return true;
		}
		return false;
	}

	/** LESCO UI 26: AD_SysConfig key, comma separated AD_Window_IDs ("*" = all) with the fast Consolidated View tables:
	 *  a big read-only table is drawn as one HTML block, a table hidden by its tab display logic is not shown */
	public static final String LESCO_CV_FAST_TABLE_WINDOWS = "LESCO_CV_FAST_TABLE_WINDOWS";
	/** LESCO UI 26: default = MR View Details, UI 27: + MR Keypunch (more windows after the user approved it) */
	private static final String LESCO_CV_FAST_TABLE_WINDOWS_DEFAULT = "1000211,1000210";

	/** LESCO UI 26: true if this window is listed in AD_SysConfig {@link #LESCO_CV_FAST_TABLE_WINDOWS} */
	public static boolean isLescoFastTableWindow(int AD_Window_ID) {
		return isLescoWindowListed(LESCO_CV_FAST_TABLE_WINDOWS, LESCO_CV_FAST_TABLE_WINDOWS_DEFAULT, AD_Window_ID);
	}

	/** LESCO UI 4: true if this tab's window is listed in AD_SysConfig {@link #LESCO_CV_TAB_TITLE_WINDOWS} */
	private boolean isLescoTabTitleWindow() {
		return isLescoButtonRowWindow() && isLescoWindowListed(LESCO_CV_TAB_TITLE_WINDOWS,
				LESCO_CV_TAB_TITLE_WINDOWS_DEFAULT, gridTab.getAD_Window_ID());
	}

	/** LESCO: true if this tab's window is listed in AD_SysConfig {@link #LESCO_CV_UI_WINDOWS} */
	private boolean isLescoButtonRowWindow() {
		return gridTab != null && isLescoUIWindow(gridTab.getAD_Window_ID());
	}

	/*
	 * LESCO user-controlled layout (UI settings phase): the iDempiere "Window Customization" window (AD_UserDef_Win /
	 * Tab / Field, iDempiere-only tables, Compiere does not read them). iDempiere itself already applies Name (label),
	 * Displayed (hide), Seq No (order) and the tab Name to both views; the Consolidated View of a LESCO_CV_UI_WINDOWS
	 * window also follows Same Line (new row) and Column Span (width) of the customization row. A value left empty in
	 * the customization = automatic layout (3 fields per row), as before.
	 */

	/**
	 * LESCO UI 12: browser key listener for the button shortcut keys, installed once per page. Alt+Shift+A..Z / 0..9
	 * (e.code, so it does not depend on the keyboard language) presses the first button marked with that key
	 * (data-lesco-key) that is shown (offsetParent: buttons of other open windows / tabs / collapsed sections are
	 * hidden) and enabled, like a mouse click. Nothing while a modal dialog is open. Focus moves to the button first,
	 * so a value typed in a box is sent before the button runs (as with the mouse). Capture phase + stopPropagation
	 * only when a button was found, so the iDempiere Alt keys (e.g. Alt+F Find) are not triggered as well.
	 */
	private static final String LESCO_SHORTCUT_KEY_SCRIPT = "(function(){if(window.lescoShortcutKeys)return;"
			+ "window.lescoShortcutKeys=true;"
			+ "document.addEventListener('keydown',function(e){"
			+ "if(!e.altKey||!e.shiftKey||e.ctrlKey||e.metaKey)return;"
			+ "var m=/^(?:Key([A-Z])|Digit([0-9]))$/.exec(e.code||'');if(!m)return;"
			+ "var k=m[1]||m[2];"
			+ "var masks=document.querySelectorAll('.z-modal-mask');"
			+ "for(var i=0;i<masks.length;i++){if(getComputedStyle(masks[i]).display!=='none')return;}"
			+ "var list=document.querySelectorAll('[data-lesco-key=\"'+k+'\"]');"
			+ "for(var j=0;j<list.length;j++){var b=list[j];"
			+ "if(b.offsetParent===null||b.disabled||b.classList.contains('z-button-disabled'))continue;"
			+ "e.preventDefault();e.stopPropagation();"
			+ "if(e.repeat)return;"
			+ "try{b.focus();}catch(x){}"
			+ "setTimeout(function(){b.click();},50);return;}"
			+ "},true);})();";

	/**
	 * LESCO UI 12: Field Customization "Shortcut Key" (LESCO_UI_ShortcutKey, script new_ui\09) of a button: marks the
	 * button for the key listener and adds the key to its tooltip. Window Customization "Shortcut Keys" = No switches
	 * all keys of the window off. Any window with a Window Customization row (not only LESCO look windows); read when
	 * the tab is built, so a change applies when the window is opened again.
	 */
	private void lescoApplyShortcutKey(WButtonEditor editor, GridField field) {
		if (editor == null || field == null || gridTab == null)
			return;
		int windowId = gridTab.getAD_Window_ID();
		if ("N".equals(lescoWindowSetting(windowId, "LESCO_UI_ShortcutKeys")))
			return;
		String key = lescoUDString(org.compiere.model.MUserDefField.get(Env.getCtx(), field.getAD_Field_ID(),
				gridTab.getAD_Tab_ID(), windowId), "LESCO_UI_ShortcutKey");
		if (key == null)
			return;
		key = key.trim().toUpperCase();
		if (!key.matches("[A-Z0-9]"))
			return;
		org.adempiere.webui.component.Button button = editor.getComponent();
		button.setClientAttribute("data-lesco-key", key);
		String tip = button.getTooltiptext();
		button.setTooltiptext((Util.isEmpty(tip, true) ? "" : tip + " ") + "(Alt+Shift+" + key + ")");
		org.zkoss.zk.ui.util.Clients.evalJavaScript(LESCO_SHORTCUT_KEY_SCRIPT);
	}

	/** LESCO: the Window Customization row of the field for the current user/role, or null (also for non-LESCO windows) */
	private org.compiere.model.MUserDefField lescoCustomField(GridField field) {
		if (!isLescoButtonRowWindow() || field == null)
			return null;
		return org.compiere.model.MUserDefField.get(Env.getCtx(), field.getAD_Field_ID(), gridTab.getAD_Tab_ID(),
				gridTab.getAD_Window_ID());
	}

	/** LESCO: customized Same Line: TRUE = stays on the row of the field before, FALSE = starts a new row, null = not set */
	private Boolean lescoCustomSameLine(GridField field) {
		org.compiere.model.MUserDefField ud = lescoCustomField(field);
		if (ud == null || ud.getIsSameLine() == null)
			return null;
		return "Y".equals(ud.getIsSameLine());
	}

	/**
	 * LESCO: customized Column Span as columns of the 3-column Consolidated View grid. Column Span counts the input
	 * columns of the Tab View grid (normal field = 2), so: 1-2 = 1 column (normal), 3-4 = 2 columns, 5 or more = full row.
	 * Not set = 1.
	 */
	private int lescoCustomSpan(GridField field) {
		org.compiere.model.MUserDefField ud = lescoCustomField(field);
		if (ud == null || ud.getColumnSpan() <= 0)
			return 1;
		int cs = ud.getColumnSpan();
		int span = cs <= 2 ? 1 : cs <= 4 ? 2 : lescoSectionColumns;
		return Math.min(span, lescoSectionColumns);
	}

	/*
	 * LESCO UI 3 "Window UI Customization": extra LESCO columns of the Window Customization tables (script
	 * new_ui\01_ui_custom_ad_apply.sql), read only here, only for the Consolidated View of LESCO_CV_UI_WINDOWS windows.
	 *   Tab Customization:   LESCO_UI_Columns (1-4), LESCO_UI_Collapsible, LESCO_UI_StartCollapsed,
	 *                        LESCO_UI_LabelPosition (L/T), LESCO_UI_SectionColor
	 *                        (+ UI 8 LESCO_UI_SectionWidth, UI 9 LESCO_UI_SectionBgColor)
	 *   Field Customization: LESCO_UI_ButtonColor (N/B/G/O/R), LESCO_UI_ButtonWidth, LESCO_UI_InputWidth,
	 *                        LESCO_UI_SpaceBefore, LESCO_UI_GroupTitle
	 * Empty = today's LESCO look. A DB without these columns simply gives empty values.
	 */

	/** LESCO UI 3: settings of the section being built (set at the start of enterConsolidated3ColLayout) */
	private int lescoSectionColumns = 3;
	private boolean lescoSectionLabelTop = false;
	/** LESCO UI 22: label right-aligned next to its box (Compiere look), also in the header tab; default (empty or R),
	 *  false for Label Position L / T */
	private boolean lescoSectionLabelRight = false;
	private String lescoSectionColor = null;
	/** LESCO UI 10: title shown on this tab's Consolidated View section (null = no title) */
	private String lescoSectionTitleText = null;

	/** LESCO UI 10 Jump Bar: title of this tab's Consolidated View section, null if it has none */
	public String getLescoSectionTitle() {
		return consolidatedGrid != null ? lescoSectionTitleText : null;
	}

	/** LESCO UI 10 Jump Bar: the section box of this tab in the Consolidated View (scroll target), null outside it */
	public Component getLescoSectionBox() {
		return consolidatedGrid;
	}

	/**
	 * LESCO UI 10: Window UI Customization "Show Jump Bar" (LESCO_UI_JumpBar, script new_ui\07) is Yes for the window
	 * (LESCO look windows only).
	 */
	public static boolean isLescoJumpBarWindow(int adWindowId) {
		return adWindowId > 0 && isLescoUIWindow(adWindowId) && "Y".equals(lescoWindowSetting(adWindowId, "LESCO_UI_JumpBar"));
	}

	/** LESCO UI 10 Jump Bar: link text of a section without a title = Tab Customization Name, else the tab name */
	public static String lescoSectionLinkText(GridTab tab) {
		if (tab == null)
			return "";
		org.compiere.model.MUserDefTab udTab = org.compiere.model.MUserDefTab.get(Env.getCtx(), tab.getAD_Tab_ID(),
				tab.getAD_Window_ID());
		if (udTab != null && !Util.isEmpty(udTab.getName(), true))
			return udTab.getName();
		return tab.getName();
	}

	/** LESCO UI 3: default colour of section border / title */
	private static final String LESCO_CV_TITLE_COLOR = "#1f3b63";

	/**
	 * LESCO UI 8: CSS class of the Tab Customization "Section Width" of a tab (LESCO look windows only):
	 * H = lesco-cv-w-half, T = lesco-cv-w-third, W = lesco-cv-w-twothirds; Full / empty = null (full width).
	 */
	public static String lescoSectionWidthSclass(GridTab tab) {
		if (tab == null || !isLescoUIWindow(tab.getAD_Window_ID()))
			return null;
		String width = lescoUDString(org.compiere.model.MUserDefTab.get(Env.getCtx(), tab.getAD_Tab_ID(),
				tab.getAD_Window_ID()), "LESCO_UI_SectionWidth");
		return "H".equals(width) ? "lesco-cv-w-half" : "T".equals(width) ? "lesco-cv-w-third"
				: "W".equals(width) ? "lesco-cv-w-twothirds" : null;
	}

	/**
	 * LESCO UI 9: CSS background of a section from the Tab Customization "Section Background"
	 * (LESCO_UI_SectionBgColor, script new_ui\06), LESCO look windows only; empty / invalid = "#fff" (today's look).
	 */
	public static String lescoSectionBackground(GridTab tab) {
		if (tab == null || !isLescoUIWindow(tab.getAD_Window_ID()))
			return "#fff";
		String color = lescoCssColor(lescoUDString(org.compiere.model.MUserDefTab.get(Env.getCtx(), tab.getAD_Tab_ID(),
				tab.getAD_Window_ID()), "LESCO_UI_SectionBgColor"));
		return color != null ? color : "#fff";
	}

	/**
	 * LESCO UI 11: Tab Customization "Max Height (px)" (LESCO_UI_MaxHeight, script new_ui\08) of a section, LESCO look
	 * windows only; 0 = no limit (empty, or under 100 = too small to use).
	 */
	public static int lescoSectionMaxHeight(GridTab tab) {
		if (tab == null || !isLescoUIWindow(tab.getAD_Window_ID()))
			return 0;
		int height = lescoUDInt(org.compiere.model.MUserDefTab.get(Env.getCtx(), tab.getAD_Tab_ID(),
				tab.getAD_Window_ID()), "LESCO_UI_MaxHeight");
		return height >= 100 ? height : 0;
	}

	/**
	 * LESCO UI 13: Tab Customization "Fill Window Height" (LESCO_UI_FillHeight, script new_ui\10) = Yes for this tab,
	 * LESCO look windows only (used for table sections of the Consolidated View).
	 */
	public static boolean isLescoFillHeightTab(GridTab tab) {
		if (tab == null || !isLescoUIWindow(tab.getAD_Window_ID()))
			return false;
		return "Y".equals(lescoUDString(org.compiere.model.MUserDefTab.get(Env.getCtx(), tab.getAD_Tab_ID(),
				tab.getAD_Window_ID()), "LESCO_UI_FillHeight"));
	}

	/** LESCO UI 3: value of a column of a customization row, null if no row or no such column */
	private static Object lescoUDValue(PO po, String column) {
		if (po == null || po.get_ColumnIndex(column) < 0)
			return null;
		return po.get_Value(column);
	}

	/** LESCO UI 3: integer value, 0 if empty */
	private static int lescoUDInt(PO po, String column) {
		Object o = lescoUDValue(po, column);
		if (o instanceof Number)
			return ((Number) o).intValue();
		if (o instanceof String) {
			try {
				return Integer.parseInt(((String) o).trim());
			} catch (NumberFormatException e) {
				return 0;
			}
		}
		return 0;
	}

	/** LESCO UI 3: text value (Yes-No as "Y"/"N"), null if empty */
	private static String lescoUDString(PO po, String column) {
		Object o = lescoUDValue(po, column);
		if (o == null)
			return null;
		if (o instanceof Boolean)
			return ((Boolean) o).booleanValue() ? "Y" : "N";
		String s = o.toString().trim();
		return s.isEmpty() ? null : s;
	}

	/** LESCO UI 3: a colour typed by the user, accepted only as #hex or a colour name (nothing else gets into the CSS) */
	private static String lescoCssColor(String color) {
		if (color == null)
			return null;
		return color.matches("#[0-9A-Fa-f]{3,8}|[A-Za-z]{3,20}") ? color : null;
	}

	/** LESCO UI 3: inline style of a coloured button (list LESCO UI Button Colour), "" for Normal / empty */
	private static String lescoButtonColorStyle(String code) {
		String color = "B".equals(code) ? "#2a6fdb" : "G".equals(code) ? "#2e8b57" : "O".equals(code) ? "#e67e22"
				: "R".equals(code) ? "#c0392b" : null;
		if (color == null)
			return "";
		return " background: " + color + " !important; color: #fff !important; border-color: " + color + " !important;";
	}

	/** LESCO UI 3: small sub-title row (Field Customization Group Title) */
	private Div lescoGroupTitle(String text) {
		Div title = new Div();
		title.setSclass("lesco-cv-group-title");
		String color = lescoSectionColor != null ? lescoSectionColor : LESCO_CV_TITLE_COLOR;
		title.setStyle("grid-column: 1 / -1; font-weight: 600; font-size: 12px; color: " + color
				+ "; margin: 6px 0 2px 0;");
		org.zkoss.zul.Label label = new org.zkoss.zul.Label(text);
		// the theme colours every z-label itself, so the colour must be on the label
		label.setStyle("color: " + color + "; font-weight: 600; font-size: 12px;");
		title.appendChild(label);
		return title;
	}

	/** LESCO UI 3: appends n empty cells (Empty Cells Before); the first starts a new row if asked */
	private static void lescoAddSpacers(Div container, int n, boolean firstStartsRow) {
		for (int i = 0; i < Math.min(n, 12); i++) {
			Div spacer = new Div();
			spacer.setSclass("lesco-cv-spacer");
			spacer.setStyle("min-height: 1px;" + (i == 0 && firstStartsRow ? " grid-column-start: 1;" : ""));
			container.appendChild(spacer);
		}
	}

	/**
	 * LESCO UI 3: Group Title and Empty Cells Before of a non-button field, appended before the field box.
	 * @return true if the empty cells already started the new row the field asked for
	 */
	private boolean lescoAddBeforeField(GridField field, Div container) {
		org.compiere.model.MUserDefField ud = lescoCustomField(field);
		if (ud == null)
			return false;
		String groupTitle = lescoUDString(ud, "LESCO_UI_GroupTitle");
		if (groupTitle != null)
			container.appendChild(lescoGroupTitle(groupTitle));
		int spaces = lescoUDInt(ud, "LESCO_UI_SpaceBefore");
		boolean newRow = Boolean.FALSE.equals(lescoCustomSameLine(field));
		lescoAddSpacers(container, spaces, newRow);
		return spaces > 0 && newRow;
	}

	/**
	 * LESCO: places a field box of the Consolidated View grid by its Window Customization: Same Line = No -> starts in
	 * column 1 of a new row (CSS grid places an item that must start in column 1 on the next row when the current row
	 * already has items); span = width in columns. Nothing set = automatic placement.
	 */
	private void applyLescoCustomLayout(GridField field, Div wrapper, int span) {
		applyLescoCustomLayout(field, wrapper, span, false);
	}

	/** LESCO: as above; newRowDone = the empty cells before the field already started the new row */
	private void applyLescoCustomLayout(GridField field, Div wrapper, int span, boolean newRowDone) {
		boolean newRow = !newRowDone && Boolean.FALSE.equals(lescoCustomSameLine(field));
		if (!newRow && span <= 1)
			return;
		String gridColumn = newRow ? "grid-column: 1 / span " + span + ";" : "grid-column: span " + span + ";";
		String style = wrapper.getStyle();
		wrapper.setStyle((style != null ? style + " " : "") + gridColumn);
	}

	/** 2026-07-06
	 * Ahmad Raza: Renders one field (label + input, checkbox, or button) into a target container
	 * for Consolidated View. Dispatches on field type:
	 * <ul>
	 *   <li><b>Normal field (has label):</b> wraps label (flex: 0 0 130px) + input (flex: 1 1 auto)
	 *       in a flex-row Div with class "consolidated-field-wrap".</li>
	 *   <li><b>YesNo / Button:</b> appended to a shared "button-row" Div so consecutive
	 *       checkboxes/buttons share one grid cell instead of each consuming a full column.</li>
	 *   <li><b>FieldOnly:</b> input appended directly with a left margin to align with the
	 *       input column (no label rendered).</li>
	 * </ul>
	 * Called both for regular fields in the main loop and for fields inside a {@code [[Grid]]}
	 * compound group block. All moved components are recorded in {@code units} via
	 * {@link #captureAndMoveUnit} so they can be restored on exit.
	 *
	 * @param editor              the field editor whose component to render
	 * @param container           the Div to append the rendered wrapper into
	 * @param units               accumulator for captureAndMoveUnit records (restored on exit)
	 * @param currentButtonRowRef single-element array holding the active button-row Div; null = none open
	 */
	private void appendConsolidatedFieldToContainer(WEditor editor, Div container,
			List<Object[]> units, Div[] currentButtonRowRef) {
		GridField field = editor.getGridField();
		Component comp = editor.getComponent();

		boolean paintLabel = !(field.getDisplayType() == DisplayType.Button
				|| field.getDisplayType() == DisplayType.YesNo || field.isFieldOnly());

		if (paintLabel) {
			// the label's parent is always the "form-label" Div; rebuild it side-by-side with input
			Component labelDiv = editor.getLabel().getParent();
			if (labelDiv == null || labelDiv.getParent() == null) return;
			boolean newRowDone = lescoAddBeforeField(field, container);
			Div wrapper = new Div();
			wrapper.setSclass("consolidated-field-wrap");
			// LESCO UI 3 Label Position = Top: label above the box
			if (lescoSectionLabelTop)
				wrapper.setStyle("display: flex; flex-direction: column; align-items: stretch; gap: 2px; min-width: 0; "
						+ "width: 100%; margin-bottom: 4px; padding-right: 8px; box-sizing: border-box;");
			else
				wrapper.setStyle("display: flex; align-items: center; gap: 6px; min-width: 0; width: 100%; margin-bottom: 4px;");
			// LESCO_CV_UI_WINDOWS header tab: labels left-aligned, so all labels of a column start at one line
			// LESCO UI 22: Label Position = R -> right-aligned next to the box like Compiere (no gap label -> box)
			String labelAlign = isLescoButtonRowWindow() && !lescoSectionLabelRight
					&& (gridTab.getTabLevel() == 0 || lescoSectionLabelTop) ? "left" : "right";
			units.add(captureAndMoveUnit(labelDiv,
					(lescoSectionLabelTop ? "flex: 0 0 auto; max-width: none; " : "flex: 0 0 130px; max-width: 130px; ")
							+ "text-align: " + labelAlign + "; "
							+ "white-space: normal; overflow: visible; word-break: break-word;"));
			int span = lescoCustomSpan(field);
			int inputWidth = lescoUDInt(lescoCustomField(field), "LESCO_UI_InputWidth");
			if (inputWidth > 0) {
				// LESCO UI 3 Input Width (px): fixed width, never wider than the field box
				units.add(captureAndMoveUnit(comp, "flex: 0 0 auto; min-width: 0; width: " + Math.max(inputWidth, 20)
						+ "px; max-width: 100%;"));
				if (comp instanceof HtmlBasedComponent) {
					((HtmlBasedComponent) comp).setHflex(null);
					((HtmlBasedComponent) comp).setWidth(null);
				}
			} else
				// a field made wider by the Window Customization (or with the label on top) gets a wider input too
				units.add(captureAndMoveUnit(comp, "flex: 1 1 auto; min-width: 0; max-width: "
						+ (span > 1 || lescoSectionLabelTop ? "none" : "160px") + ";"));
			wrapper.appendChild(labelDiv);
			wrapper.appendChild(comp);
			applyLescoCustomLayout(field, wrapper, span, newRowDone);
			container.appendChild(wrapper);
			currentButtonRowRef[0] = null;
		} else if (field.getDisplayType() == DisplayType.Button) {
			// LESCO: in the windows of LESCO_CV_UI_WINDOWS consecutive buttons share one full-width block of
			// compact buttons, as many per line as fit (UI 15), whatever AD_Field.IsSameLine says (the AD is shared
			// with Compiere and stays unchanged)
			boolean buttonFlow = isLescoButtonRowWindow();
			// Window Customization "Same Line = No" on a button: it starts a new button block (new row)
			boolean customNewRow = buttonFlow && Boolean.FALSE.equals(lescoCustomSameLine(field));
			// LESCO UI 3 Group Title on a button: sub-title, then a new button block (button group)
			org.compiere.model.MUserDefField udButton = buttonFlow ? lescoCustomField(field) : null;
			String buttonGroupTitle = lescoUDString(udButton, "LESCO_UI_GroupTitle");
			if (buttonGroupTitle != null) {
				container.appendChild(lescoGroupTitle(buttonGroupTitle));
				customNewRow = true;
			}
			// LESCO UI 21 (Compiere look, e.g. CU Queue: Batch | Filter Show All): Window Customization "Same Line = Yes"
			// on a button right after a normal field -> the button takes the next cell of that field's row (not a
			// full-width row); the buttons after it join it. Only where it is set, the AD stays unchanged.
			Component lastInSection = container.getLastChild();
			boolean inlineCell = buttonFlow && !customNewRow && currentButtonRowRef[0] == null
					&& Boolean.TRUE.equals(lescoCustomSameLine(field))
					&& lastInSection instanceof HtmlBasedComponent
					&& ((HtmlBasedComponent) lastInSection).getSclass() != null
					&& ((HtmlBasedComponent) lastInSection).getSclass().contains("consolidated-field-wrap");
			if (currentButtonRowRef[0] == null || (!field.isSameLine() && !buttonFlow) || customNewRow) {
				currentButtonRowRef[0] = new Div();
				currentButtonRowRef[0].setSclass("consolidated-button-row");
				if (inlineCell)
					currentButtonRowRef[0].setStyle("display: flex; flex-wrap: wrap; align-items: center; "
							+ "align-self: center; gap: 6px 8px; min-width: 0; box-sizing: border-box; "
							+ "margin: 0 0 4px 0;");
				else if (buttonFlow)
					// LESCO UI 15 compact buttons: a wrapping row, as many buttons per line as fit (no 6-per-line
					// limit any more), the rest wraps (never past the box border); little space below
					currentButtonRowRef[0].setStyle("display: flex; flex-wrap: wrap; align-items: center; "
							+ "gap: 6px 8px; grid-column: 1 / -1; min-width: 0; "
							+ "box-sizing: border-box; margin: 2px 0;");
				else
					currentButtonRowRef[0].setStyle("display: flex; gap: 8px; grid-column: 1 / -1; width: 100%; "
							+ "box-sizing: border-box; margin-top: 2px;");
				container.appendChild(currentButtonRowRef[0]);
			}
			String buttonLabel = comp instanceof org.zkoss.zul.Button
					? ((org.zkoss.zul.Button) comp).getLabel() : null;
			String buttonWidthPct = (buttonLabel != null && buttonLabel.length() <= 15) ? "12%" : "25%";
			// LESCO UI 15 compact buttons: width fits the label, at least LESCO_BUTTON_MIN_WIDTH so short buttons
			// still look even (Compiere look); Button Width (Field Customization) = exact width
			String buttonSize = buttonFlow
					? "flex: 0 0 auto; width: auto; min-width: " + LESCO_BUTTON_MIN_WIDTH + "; max-width: 100%;"
					: "flex: 0 0 " + buttonWidthPct + "; min-width: 0; width: " + buttonWidthPct + ";";
			// LESCO UI 3: Empty Cells Before (in the button row), Button Width (px), Button Colour
			String buttonExtra = "";
			if (udButton != null) {
				// each empty cell = a gap as wide as a short button
				for (int s = 0; s < Math.min(lescoUDInt(udButton, "LESCO_UI_SpaceBefore"), 12); s++) {
					Div spacer = new Div();
					spacer.setSclass("lesco-cv-spacer");
					spacer.setStyle("flex: 0 0 " + LESCO_BUTTON_MIN_WIDTH + "; min-height: 1px;");
					currentButtonRowRef[0].appendChild(spacer);
				}
				int buttonWidth = lescoUDInt(udButton, "LESCO_UI_ButtonWidth");
				if (buttonWidth > 0) {
					buttonWidth = Math.max(40, Math.min(buttonWidth, 1200));
					buttonSize = "flex: 0 0 " + buttonWidth + "px; width: " + buttonWidth + "px; min-width: 0; max-width: 100%;";
				}
				buttonExtra += lescoButtonColorStyle(lescoUDString(udButton, "LESCO_UI_ButtonColor"));
			}
			Object[] buttonUnit = captureAndMoveUnit(comp, buttonSize + buttonExtra);
			units.add(buttonUnit);
			// Clear hflex/width so flex sizing overrides ZK's client-side stretch
			if (comp instanceof HtmlBasedComponent) {
				((HtmlBasedComponent) comp).setHflex(null);
				((HtmlBasedComponent) comp).setWidth(null);
			}
			currentButtonRowRef[0].appendChild(comp);
		} else if (field.getDisplayType() == DisplayType.YesNo) {
			// [label 130px] [checkbox only] — mirrors regular input layout
			if (comp instanceof org.zkoss.zul.Checkbox) {
				org.zkoss.zul.Checkbox cb = (org.zkoss.zul.Checkbox) comp;
				comp.setAttribute("consolidated.checkbox.original.label", cb.getLabel());
				cb.setLabel("");
			}
			boolean newRowDone = lescoAddBeforeField(field, container);
			Div labelDiv = new Div();
			// LESCO UI 3 Label Position = Top: label above the checkbox
			labelDiv.setStyle((lescoSectionLabelTop ? "flex: 0 0 auto; max-width: none; text-align: left; "
					: "flex: 0 0 130px; max-width: 130px; text-align: right; ")
					+ "white-space: normal; overflow: visible; word-break: break-word; "
					+ "font-size: 11px;");
			labelDiv.appendChild(new org.zkoss.zul.Label(field.getHeader() != null ? field.getHeader() : ""));
			Div wrapper = new Div();
			wrapper.setSclass("consolidated-field-wrap");
			wrapper.setStyle(lescoSectionLabelTop
					? "display: flex; flex-direction: column; align-items: flex-start; gap: 2px; min-width: 0; width: 100%; margin-bottom: 4px;"
					: "display: flex; align-items: center; gap: 0; min-width: 0; width: 100%; margin-bottom: 4px;");
			units.add(captureAndMoveUnit(comp, "flex: 0 0 auto;"));
			if (comp instanceof HtmlBasedComponent) {
				((HtmlBasedComponent) comp).setHflex(null);
				((HtmlBasedComponent) comp).setWidth(null);
			}
			wrapper.appendChild(labelDiv);
			wrapper.appendChild(comp);
			applyLescoCustomLayout(field, wrapper, lescoCustomSpan(field), newRowDone);
			container.appendChild(wrapper);
			currentButtonRowRef[0] = null;
		} else {
			lescoAddBeforeField(field, container);
			// fieldOnly: no label, offset by label zone so input aligns with other inputs (none when labels are on top)
			units.add(captureAndMoveUnit(comp, "min-width: 0; max-width: 160px; margin-left: "
					+ (lescoSectionLabelTop ? "0" : "136px") + ";"));
			container.appendChild(comp);
			currentButtonRowRef[0] = null;
		}
	}

	/** UI plan (Sir, 1 Jan 2027): true = this tab's fields stand in named boxes of the new layout (their closed titles show values) */
	private boolean lescoNlGroupsBuilt;

	/**
	 * UI plan (Sir, 1 Jan 2027): the fields of this tab in the named boxes of the new layout (LescoTestingPage.newLayout), label above
	 * the box, several per row. The same field components are moved (as by appendConsolidatedFieldToContainer for the normal grid), so
	 * everything works as before; a field not named in a box goes at the end of the last box, so no field is ever lost.
	 */
	private void lescoBuildGroups(LescoTestingPage.NewLayout layout, List<LescoTestingPage.LayoutGroup> groups, Div grid,
			List<Object[]> units) {
		LayoutUtils.addSclass("lesco-nl-host", grid);
		boolean oldTop = lescoSectionLabelTop, oldRight = lescoSectionLabelRight;
		lescoSectionLabelTop = true;
		lescoSectionLabelRight = false;
		try {
			// the fields that can be shown, by column name, in AD order
			Map<String, WEditor> byColumn = new java.util.LinkedHashMap<String, WEditor>();
			for (WEditor e : editors) {
				GridField f = e.getGridField();
				if (f == null || !f.isDisplayed() || f.isHeading() || f.isToolbarButton() || layout.isHidden(f.getColumnName()))
					continue; // a hidden column (e.g. CS_PANELFILTER_ID) stays in the hidden normal form: not shown, still works
				Component c = e.getComponent();
				if (c == null || c.getParent() == null)
					continue;
				byColumn.put(f.getColumnName().toUpperCase(), e);
			}
			Div lastBody = null;
			for (LescoTestingPage.LayoutGroup g : groups) {
				LescoTestingPage.GroupBox box = LescoTestingPage.groupBox(gridTab, g);
				Div body = box.body();
				LayoutUtils.addSclass("lesco-nl-fields", body);
				body.setStyle("display: grid; grid-template-columns: repeat(" + layout.getColumns() + ", minmax(0, 1fr)); gap: 8px 12px;");
				Div[] buttonRow = {null};
				for (String column : g.getColumns()) {
					WEditor e = byColumn.remove(column);
					if (e != null)
						lescoNlAppend(layout, e, body, units, buttonRow);
				}
				grid.appendChild(box.root());
				lastBody = body;
			}
			if (lastBody != null) {
				Div[] buttonRow = {null};
				for (WEditor e : byColumn.values())
					lescoNlAppend(layout, e, lastBody, units, buttonRow);
			}
			lescoNlGroupsBuilt = true;
		} finally {
			lescoSectionLabelTop = oldTop;
			lescoSectionLabelRight = oldRight;
		}
		LescoTestingPage.refreshPeeks(gridTab.getWindowNo());
	}

	/** UI plan: one field into a named box; a wide field (Name, Address) takes two places of the row */
	private void lescoNlAppend(LescoTestingPage.NewLayout layout, WEditor editor, Div body, List<Object[]> units, Div[] buttonRow) {
		int before = body.getChildren().size();
		appendConsolidatedFieldToContainer(editor, body, units, buttonRow);
		if (layout.isWide(editor.getGridField().getColumnName()) && body.getChildren().size() > before
				&& body.getLastChild() instanceof HtmlBasedComponent)
			LayoutUtils.addSclass("lesco-nl-wide", (HtmlBasedComponent) body.getLastChild());
	}

	/** 2026-07-06
	 * Ahmad Raza: Rebuilds this tab's Single Row Layout form into a compact 3-column CSS grid
	 * for Consolidated View. The normal ZK {@link #form} Grid is hidden (not destroyed), so
	 * all editor state, event listeners, and display-logic wiring are preserved intact for
	 * restoration when the user switches back to Tab View.
	 * <p>
	 * Each displayed, non-heading, non-toolbar-button field is processed by
	 * {@link #appendConsolidatedFieldToContainer}. Fields tagged with {@code [[Grid]]} in
	 * {@code AD_Field.Description} are grouped into a single bordered compound row that spans
	 * multiple outer columns, with a shared label and all inputs side-by-side separated by
	 * vertical dividers. The grouped inputs are sized client-side by injected JavaScript using
	 * a {@code MutationObserver} that fires 150 ms after ZK's last DOM mutation, then reveals
	 * the wrapper (which starts as {@code visibility:hidden} to prevent flicker).
	 * </p>
	 * No-op if the 3-column grid is already active, or if there is no form (e.g. tree tabs).
	 */
	public void enterConsolidated3ColLayout() {
		if (consolidatedGrid != null || form == null || form.getParent() == null)
			return;

		// Hide any other siblings of form inside the formDiv (e.g. the empty field-group
		// tabbox, which can be flipped back to visible later by activate()) so nothing
		// but the new 3-column grid shows below the section header.
		List<HtmlBasedComponent> hiddenSiblings = new ArrayList<HtmlBasedComponent>();
		for (Component sib = form.getParent().getFirstChild(); sib != null; sib = sib.getNextSibling()) {
			if (sib == form)
				continue;
			if (sib instanceof HtmlBasedComponent && ((HtmlBasedComponent) sib).isVisible()) {
				((HtmlBasedComponent) sib).setVisible(false);
				hiddenSiblings.add((HtmlBasedComponent) sib);
			}
		}
		consolidatedHiddenSiblings = hiddenSiblings;

		Div grid = new Div();
		grid.setSclass("consolidated-3col-grid");
		grid.setStyle("display: grid; grid-template-columns: repeat(3, 1fr); "
				+ "padding: 6px 10px; box-sizing: border-box; width: 100%;");
		// LESCO_CV_UI_WINDOWS: the section is a bordered box, titled with the tab's first field group (e.g. "Customer
		// Detail"); grid and title are new components, dropped on exit, so the Tab View stays unchanged
		// LESCO UI 3: section settings of the Tab Customization (defaults = today's LESCO look)
		lescoSectionColumns = 3;
		lescoSectionLabelTop = false;
		lescoSectionLabelRight = false;
		lescoSectionColor = null;
		lescoSectionTitleText = null;
		if (isLescoButtonRowWindow()) {
			// Window Customization: the Name of the Tab Customization is the section title
			org.compiere.model.MUserDefTab udTab = org.compiere.model.MUserDefTab.get(Env.getCtx(),
					gridTab.getAD_Tab_ID(), gridTab.getAD_Window_ID());
			int columns = lescoUDInt(udTab, "LESCO_UI_Columns");
			if (columns >= 1 && columns <= 4)
				lescoSectionColumns = columns;
			lescoSectionLabelTop = "T".equals(lescoUDString(udTab, "LESCO_UI_LabelPosition"));
			// LESCO UI 22: right-aligned next to the box is the default for every window (empty or R); L = the old
			// left-aligned header look (opt-out per section), T = on top
			String labelPosition = lescoUDString(udTab, "LESCO_UI_LabelPosition");
			lescoSectionLabelRight = !"L".equals(labelPosition) && !"T".equals(labelPosition);
			lescoSectionColor = lescoCssColor(lescoUDString(udTab, "LESCO_UI_SectionColor"));
			boolean collapsible = "Y".equals(lescoUDString(udTab, "LESCO_UI_Collapsible"));
			boolean startCollapsed = collapsible && "Y".equals(lescoUDString(udTab, "LESCO_UI_StartCollapsed"));
			String sectionBackground = lescoSectionBackground(gridTab);
			// LESCO UI 11 Max Height: a taller section scrolls inside its own box (0 = no limit)
			int maxHeight = lescoSectionMaxHeight(gridTab);
			// LESCO UI 23 Column Width (px): each column this wide, columns packed from the left with a small gap (less
			// space between the fields); empty / under 150 = the columns spread over the full width (1fr)
			// 1 = fit to content like Compiere (ALayout: each column as wide as its widest field, little space between)
			int columnWidth = lescoUDInt(udTab, "LESCO_UI_ColumnWidth");
			String gridColumns = columnWidth == 1
					? "grid-template-columns: repeat(" + lescoSectionColumns + ", max-content); column-gap: 16px; "
							+ "justify-content: start; "
					: columnWidth >= 150
					? "grid-template-columns: repeat(" + lescoSectionColumns + ", minmax(0, " + Math.min(columnWidth, 2000)
							+ "px)); column-gap: 16px; justify-content: start; "
					: "grid-template-columns: repeat(" + lescoSectionColumns + ", 1fr); ";
			grid.setStyle("display: grid; " + gridColumns
					+ "padding: 6px 10px; " + LESCO_CV_SECTION_STYLE + "width: calc(100% - 24px); "
					// LESCO UI 9 Section Background (empty = white)
					+ "background: " + sectionBackground + ";"
					+ (lescoSectionColor != null ? " border-color: " + lescoSectionColor + ";" : "")
					+ (maxHeight > 0 ? " max-height: " + maxHeight + "px; overflow-y: auto;" : ""));
			// LESCO UI 8 Section Width: class read by the side-by-side CSS of the Consolidated View layout
			String widthSclass = lescoSectionWidthSclass(gridTab);
			if (widthSclass != null)
				LayoutUtils.addSclass(widthSclass, grid);
			String groupTitle = LescoTestingPage.tabTitle(gridTab); // LESCO testing page: every tab has its title
			if (groupTitle == null && udTab != null && !Util.isEmpty(udTab.getName(), true))
				groupTitle = udTab.getName();
			// LESCO UI 4: LESCO_CV_TAB_TITLE_WINDOWS -> the tab name is the section title (field groups become sub-titles)
			if (groupTitle == null && isLescoTabTitleWindow())
				groupTitle = gridTab.getName();
			for (GridField f : gridTab.getFields()) {
				if (groupTitle != null)
					break;
				if (f.isDisplayed() && !Util.isEmpty(f.getFieldGroup(), true)) {
					groupTitle = f.getFieldGroup();
					break;
				}
			}
			// a collapsible section always needs a title to click on
			if (groupTitle == null && collapsible)
				groupTitle = gridTab.getName();
			// LESCO UI 10 Jump Bar: the link of this section uses the same text as its title
			lescoSectionTitleText = groupTitle;
			if (groupTitle != null) {
				Div title = new Div();
				title.setSclass("lesco-cv-section-title");
				String color = lescoSectionColor != null ? lescoSectionColor : LESCO_CV_TITLE_COLOR;
				title.setStyle("grid-column: 1 / -1; font-weight: 600; font-size: 13px; color: " + color + "; "
						+ "border-bottom: 1px solid " + (lescoSectionColor != null ? lescoSectionColor : "#c9d4e2")
						+ "; padding: 0 0 4px 0; margin-bottom: 6px;"
						+ (collapsible ? " cursor: pointer; user-select: none;" : "")
						// LESCO UI 11: in a section with Max Height the title stays on top while its fields scroll
						// (the shadow covers the 6px top padding of the box, so no field shows above the title)
						+ (maxHeight > 0 ? " position: sticky; top: 0; z-index: 2; background: " + sectionBackground
								+ "; box-shadow: 0 -6px 0 0 " + sectionBackground + ";" : ""));
				final org.zkoss.zul.Label titleLabel = new org.zkoss.zul.Label(
						collapsible ? (startCollapsed ? "▸ " : "▾ ") + groupTitle : groupTitle);
				// the theme colours every z-label itself, so the colour must be on the label (the Div colour is ignored)
				titleLabel.setStyle("color: " + color + "; font-weight: 600; font-size: 13px;");
				title.appendChild(titleLabel);
				grid.appendChild(title);
				if (collapsible) {
					// LESCO UI 3 Collapsible Section: a click on the title hides / shows everything else of the section
					// (CSS class, so the display logic of the fields keeps working underneath)
					if (startCollapsed)
						LayoutUtils.addSclass("lesco-cv-collapsed", grid);
					final Div sectionGrid = grid;
					final String titleText = groupTitle;
					title.addEventListener(Events.ON_CLICK, new EventListener<Event>() {
						@Override
						public void onEvent(Event event) throws Exception {
							boolean collapsed = sectionGrid.getSclass() != null
									&& sectionGrid.getSclass().contains("lesco-cv-collapsed");
							// add / remove only the collapsed class (keeps the Section Width class)
							if (collapsed)
								LayoutUtils.removeSclass("lesco-cv-collapsed", sectionGrid);
							else
								LayoutUtils.addSclass("lesco-cv-collapsed", sectionGrid);
							titleLabel.setValue((collapsed ? "▾ " : "▸ ") + titleText);
						}
					});
				}
			}
		}

		// Compact the field inputs (height/width) for this consolidated 3-column layout only;
		// scoped by class so the normal Tab View field sizing is never affected.
		Style compactStyle = new Style();
		compactStyle.setContent(
				".consolidated-3col-grid input:not([type='checkbox']):not([type='radio']), "
				+ ".consolidated-3col-grid input.z-textbox-input, "
				+ ".consolidated-3col-grid .z-decimalbox-input, "
				+ ".consolidated-3col-grid .z-combobox-input, "
				+ ".consolidated-3col-grid .z-datebox-input, "
				+ ".consolidated-3col-grid .z-timebox-input, "
				+ ".consolidated-3col-grid select { "
				+ "height: 22px !important; min-height: 22px !important; "
				+ "line-height: 22px !important; padding: 1px 4px !important; "
				+ "font-size: 12px !important; box-sizing: border-box !important; } "
				+ ".consolidated-3col-grid textarea.z-textbox-input { "
				+ "height: auto !important; min-height: 50px !important; "
				+ "line-height: 1.4 !important; padding: 2px 4px !important; "
				+ "font-size: 12px !important; box-sizing: border-box !important; } "
				+ ".consolidated-3col-grid .z-textbox:not(:has(textarea)), "
				+ ".consolidated-3col-grid .z-decimalbox, "
				+ ".consolidated-3col-grid .z-combobox, "
				+ ".consolidated-3col-grid .z-datebox, "
				+ ".consolidated-3col-grid .z-timebox { "
				+ "height: 22px !important; min-height: 22px !important; } "
				+ ".consolidated-3col-grid .z-textbox:has(textarea) { "
				+ "height: auto !important; min-height: 50px !important; } "
				+ ".consolidated-3col-grid .z-combobox-btn, "
				+ ".consolidated-3col-grid .z-combobox-button { "
				+ "height: 22px !important; min-height: 22px !important; "
				+ "line-height: 22px !important; } "
				+ ".consolidated-button-row button, "
				+ ".consolidated-button-row .z-button { "
				+ "height: 22px !important; min-height: 22px !important; "
				+ "line-height: 20px !important; padding: 1px 12px !important; "
				+ "font-size: 12px !important; box-sizing: border-box !important; "
				+ "white-space: nowrap !important; overflow: hidden !important; "
				+ "text-overflow: ellipsis !important; } "
				+ ".consolidated-3col-grid .consolidated-field-wrap .z-label, "
				+ ".consolidated-3col-grid .consolidated-field-wrap label { "
				+ "font-size: 11px !important; } "
				+ ".consolidated-3col-grid textarea.z-textbox, "
				+ ".consolidated-3col-grid textarea.z-textbox-input, "
				+ ".consolidated-3col-grid textarea.z-textbox-inp { "
				+ "height: auto !important; min-height: 50px !important; "
				+ "overflow: hidden !important; resize: none !important; "
				+ "line-height: 1.4 !important; padding: 2px 4px !important; "
				+ "font-size: 12px !important; box-sizing: border-box !important; } "
				+ ".consolidated-3col-grid .z-checkbox { "
				+ "display: flex !important; flex-direction: row-reverse !important; "
				+ "justify-content: flex-start !important; align-items: center !important; "
				+ "gap: 4px !important; width: auto !important; } "
				+ ".consolidated-3col-grid .consolidated-field-wrap .z-button { "
				+ "height: 22px !important; min-height: 22px !important; "
				+ "line-height: 20px !important; vertical-align: middle !important; } "
				// Compound grouped field: strip individual input borders so only the
				// outer wrapper border is visible, then add vertical dividers between cells.
				+ ".consolidated-compound-wrapper input, "
				+ ".consolidated-compound-wrapper select, "
				+ ".consolidated-compound-wrapper .z-textbox, "
				+ ".consolidated-compound-wrapper .z-decimalbox, "
				+ ".consolidated-compound-wrapper .z-combobox, "
				+ ".consolidated-compound-wrapper .z-combobox-input, "
				+ ".consolidated-compound-wrapper .z-datebox, "
				+ ".consolidated-compound-wrapper .z-timebox { "
				+ "border: none !important; box-shadow: none !important; "
				+ "outline: none !important; background: transparent !important; "
				+ "text-align: right !important; } "
				// Stretch children to full height so vertical dividers touch the outer border
				+ ".consolidated-compound-wrapper { align-items: stretch !important; } "
				+ ".consolidated-compound-wrapper > * { display: flex !important; align-items: center !important; } "
				// Vertical divider on every direct child except the last
				+ ".consolidated-compound-wrapper > *:not(:last-child) { "
				+ "border-right: 1px solid #e4e4e4 !important; } "
				// Separator before the dropdown arrow, touching top and bottom border
				+ ".consolidated-compound-wrapper .z-combobox-btn, "
				+ ".consolidated-compound-wrapper .z-combobox-button { "
				+ "border: none !important; background: transparent !important; "
				+ "box-shadow: none !important; align-self: stretch !important; "
				+ "border-left: 1px solid #e4e4e4 !important; } "
				// Plain text inputs (no combobox button inside): overflow hidden to honour JS-set width
				+ ".consolidated-compound-wrapper > *:not(:has(.z-combobox-btn)):not(:has(.z-combobox-button)):not(:has(button)) { "
				+ "overflow: hidden !important; } "
				// LESCO UI 3 Collapsible Section: collapsed = only the title row stays
				+ ".consolidated-3col-grid.lesco-cv-collapsed > *:not(.lesco-cv-section-title) { "
				+ "display: none !important; } "
				+ ".consolidated-3col-grid.lesco-cv-collapsed > .lesco-cv-section-title { "
				+ "border-bottom: none !important; margin-bottom: 0 !important; padding-bottom: 0 !important; } "
				// LESCO UI 8 Section Width (side by side): the Consolidated View Vlayout (sclass lesco-cv-layout, set by
				// DetailPane) becomes a wrapping flex row; its inner wrappers are "display: contents", so every section
				// (form div / table placeholder) is a flex item: full width, or half / third / two thirds when its section
				// carries a lesco-cv-w-* class. A wrapper ZK hid itself (inline display:none) stays hidden.
				+ ".z-vlayout.lesco-cv-layout { display: flex !important; flex-wrap: wrap !important; "
				+ "align-items: flex-start; align-content: flex-start; } "
				+ ".lesco-cv-layout > .z-vlayout-inner { display: contents; } "
				// shrink 1: a full-width table box (100% + its 24px margins) shrinks into its row, no horizontal scrollbar
				+ ".lesco-cv-layout > .z-vlayout-inner > * { flex: 1 1 100%; max-width: 100%; min-width: 0; "
				+ "box-sizing: border-box; } "
				// form sections: the flex item is the form div (no margin), the bordered grid inside has the margins
				+ ".lesco-cv-layout > .z-vlayout-inner > *:has(.lesco-cv-w-half) { flex-basis: 50%; max-width: 50%; } "
				+ ".lesco-cv-layout > .z-vlayout-inner > *:has(.lesco-cv-w-third) { flex-basis: 33.333%; max-width: 33.333%; } "
				+ ".lesco-cv-layout > .z-vlayout-inner > *:has(.lesco-cv-w-twothirds) { flex-basis: 66.666%; max-width: 66.666%; } "
				// table sections: the flex item is the bordered box itself, with 12px left + right margin
				+ ".lesco-cv-layout > .z-vlayout-inner > .lesco-cv-w-half { flex-basis: calc(50% - 24px); max-width: calc(50% - 24px); } "
				+ ".lesco-cv-layout > .z-vlayout-inner > .lesco-cv-w-third { flex-basis: calc(33.333% - 24px); max-width: calc(33.333% - 24px); } "
				+ ".lesco-cv-layout > .z-vlayout-inner > .lesco-cv-w-twothirds { flex-basis: calc(66.666% - 24px); max-width: calc(66.666% - 24px); } "
				+ "@media (max-width: 1000px) { .lesco-cv-layout > .z-vlayout-inner > * { "
				+ "flex-basis: 100% !important; max-width: 100% !important; } }");
		grid.appendChild(compactStyle);

		// UI plan (Sir, 1 Jan 2027): a tab of a testing-page box with the new layout -> its fields go into named boxes, or its
		// buttons stay at the bottom of the screen (LescoTestingPage.newLayout); every other tab / window: null = unchanged
		LescoTestingPage.NewLayout lescoNl = LescoTestingPage.newLayout(gridTab);
		List<LescoTestingPage.LayoutGroup> lescoNlGroups = lescoNl == null ? null : lescoNl.groups(gridTab.getTabNo());
		if (lescoNlGroups != null && lescoNlGroups.isEmpty())
			lescoNlGroups = null;
		if (lescoNl != null && lescoNl.isBar(gridTab.getTabNo()))
			LayoutUtils.addSclass("lesco-nl-bar", grid);
		if (lescoNl != null && lescoNl.isLine(gridTab.getTabNo()))
			LayoutUtils.addSclass("lesco-nl-line", grid); // fields and buttons in one line (CSS of the testing page)
		if (lescoNl != null) {
			// normal window (e.g. Customer Services Panel from the menu): the CSS of the new layout (the testing page has its own)
			org.zkoss.zul.Style lescoNlStyle = LescoTestingPage.realWindowStyle(gridTab);
			if (lescoNlStyle != null)
				grid.appendChild(lescoNlStyle);
			int shown = 0;
			for (WEditor e : editors) {
				GridField f = e.getGridField();
				if (f != null && f.isDisplayed() && !f.isHeading() && !f.isToolbarButton() && !lescoNl.isHidden(f.getColumnName()))
					shown++;
			}
			if (shown == 0) {
				// a tab without a field to show (e.g. "User", or a heading tab whose heading field is hidden): no empty box
				LayoutUtils.addSclass("lesco-nl-empty", grid);
				lescoNlGroups = null;
			} else if (lescoNlGroups == null && !lescoNl.isBar(gridTab.getTabNo()) && !lescoNl.isLine(gridTab.getTabNo()))
				// a form tab the layout does not name: all its fields in one open box titled with the tab title
				lescoNlGroups = java.util.Collections.singletonList(lescoNl.autoGroup(gridTab.getTabNo(), LescoTestingPage.layoutTitle(gridTab)));
		}

		List<Object[]> units = new ArrayList<Object[]>();
		// Tracks the current row of consecutive Button fields (passed as single-element
		// array so it can be updated inside appendConsolidatedFieldToContainer).
		Div[] currentButtonRowRef = {null};

		// Pre-scan: collect editors tagged with [[Grid]] in AD_Field.Description.
		// These will be rendered together in a bordered group block rather than
		// individually in the main 3-col grid flow.
		final String GROUP_TAG = "[[Grid]]";
		List<WEditor> groupedEditors = new ArrayList<>();
		for (WEditor e : editors) {
			GridField f = e.getGridField();
			if (f == null || !f.isDisplayed() || f.isHeading() || f.isToolbarButton()) continue;
			Component c = e.getComponent();
			if (c == null || c.getParent() == null) continue;
			String d = f.getDescription();
			if (d != null && d.contains(GROUP_TAG)) groupedEditors.add(e);
		}
		// outerSpan: how many outer grid columns the group block occupies (1-3).
		int outerSpan = groupedEditors.isEmpty() ? 0 : Math.min(groupedEditors.size(), 3);
		// groupRendered tracks whether the group block has already been appended to grid.
		boolean[] groupRendered = {groupedEditors.isEmpty()};

		// LESCO UI 4: LESCO_CV_TAB_TITLE_WINDOWS -> a sub-title wherever the field group changes inside the section
		boolean groupSubTitles = isLescoTabTitleWindow();
		String lastFieldGroup = null;
		try {
			if (lescoNlGroups != null)
				lescoBuildGroups(lescoNl, lescoNlGroups, grid, units);
			else
			for (WEditor editor : new ArrayList<WEditor>(editors)) {
				GridField field = editor.getGridField();
				if (field == null || !field.isDisplayed() || field.isHeading() || field.isToolbarButton())
					continue;
				// UI plan: a column hidden by the new layout (e.g. CS_PANELFILTER_ID) stays in the hidden normal form
				if (lescoNl != null && lescoNl.isHidden(field.getColumnName()))
					continue;
				Component comp = editor.getComponent();
				if (comp == null || comp.getParent() == null)
					continue;

				if (groupSubTitles) {
					String fieldGroup = field.getFieldGroup();
					if (!Util.isEmpty(fieldGroup, true) && !fieldGroup.equals(lastFieldGroup)) {
						grid.appendChild(lescoGroupTitle(fieldGroup));
						currentButtonRowRef[0] = null;
					}
					lastFieldGroup = Util.isEmpty(fieldGroup, true) ? null : fieldGroup;
				}

				String fieldDesc = field.getDescription();
				boolean isGrouped = fieldDesc != null && fieldDesc.contains(GROUP_TAG);

				if (isGrouped) {
					if (!groupRendered[0]) {
						groupRendered[0] = true;
						// Compound field row: one label (from the first grouped field) followed
						// by all grouped inputs side by side, spanning outerSpan outer columns.
						Div compoundRow = new Div();
						compoundRow.setSclass("consolidated-field-wrap");
						compoundRow.setStyle("grid-column: span " + outerSpan + "; "
								+ "display: flex; align-items: center; gap: 6px; "
								+ "min-width: 0; width: 100%; margin-bottom: 4px;");

						// Label zone: use the first grouped field's labelDiv if available,
						// otherwise build a fresh one from the field header (e.g. for YesNo).
						WEditor firstGEditor = groupedEditors.get(0);
						GridField firstGField = firstGEditor.getGridField();
						Component firstLabelDiv = firstGEditor.getLabel() != null
								? firstGEditor.getLabel().getParent() : null;
						if (firstLabelDiv != null && firstLabelDiv.getParent() != null) {
							units.add(captureAndMoveUnit(firstLabelDiv,
									"flex: 0 0 130px; max-width: 130px; text-align: right; "
									+ "white-space: normal; overflow: visible; word-break: break-word;"));
							compoundRow.appendChild(firstLabelDiv);
						} else {
							Div freshLabel = new Div();
							freshLabel.setStyle("flex: 0 0 130px; max-width: 130px; text-align: right; "
									+ "white-space: normal; overflow: visible; word-break: break-word; "
									+ "font-size: 11px;");
							freshLabel.appendChild(new org.zkoss.zul.Label(
									firstGField.getHeader() != null ? firstGField.getHeader() : ""));
							compoundRow.appendChild(freshLabel);
						}

						// Bordered wrapper for all inputs together.
						// Its exact width is set client-side (see evalJavaScript below) so that
						// the right edge aligns with where normal inputs end in the last spanned column.
						// --compound-span carries the column count as a CSS custom property because
						// ZK's setAttribute() is server-side only and does not produce HTML data-* attrs.
						Div inputsWrapper = new Div();
						inputsWrapper.setSclass("consolidated-compound-wrapper");
						inputsWrapper.setStyle("flex: 1 1 auto; display: flex; align-items: stretch; gap: 0; "
								+ "min-width: 0; border: 1px solid #e4e4e4; border-radius: 3px; "
								+ "overflow: hidden; visibility: hidden; --compound-span: " + outerSpan + ";");

						// All grouped inputs inline inside the bordered wrapper — each gets an equal flex share.
						for (WEditor gEditor : groupedEditors) {
							Component gc = gEditor.getComponent();
							if (gc == null || gc.getParent() == null) continue;
							// Clear internal checkbox label so it isn't duplicated visually.
							if (gc instanceof org.zkoss.zul.Checkbox) {
								org.zkoss.zul.Checkbox cb = (org.zkoss.zul.Checkbox) gc;
								gc.setAttribute("consolidated.checkbox.original.label", cb.getLabel());
								cb.setLabel("");
							}
							units.add(captureAndMoveUnit(gc, "flex: 0 0 auto; min-width: 0;"));
							if (gc instanceof HtmlBasedComponent) {
								((HtmlBasedComponent) gc).setHflex(null);
								((HtmlBasedComponent) gc).setWidth(null);
							}
							inputsWrapper.appendChild(gc);
						}

						compoundRow.appendChild(inputsWrapper);
						grid.appendChild(compoundRow);
						currentButtonRowRef[0] = null;
					}
					// Skip: already rendered inside the compound row above.
					continue;
				}

				appendConsolidatedFieldToContainer(editor, grid, units, currentButtonRowRef);
			}
		} catch (RuntimeException e) {
			// Roll back any units already moved so we never leave a field detached
			// from the normal form Grid without it being attached anywhere else.
			for (Object[] quad : units)
				restoreUnit(quad);
			for (HtmlBasedComponent sib : hiddenSiblings)
				sib.setVisible(true);
			consolidatedHiddenSiblings = null;
			throw e;
		}

		// Hide (not detach) form: other code, e.g. switchRowPresentation() and
		// CompositeADTabbox.onActivateDetail(), assumes form always stays attached to
		// its parent and calls form.getParent() unconditionally. Mirror exactly what
		// switchRowPresentation() does when it hides form, including clearing the
		// parent's "overflow-y: visible" style, since that pairing is what avoids any
		// residual reserved height from the now-empty form Grid.
		Component formParent = form.getParent();
		consolidatedFormParentOriginalStyle = formParent instanceof HtmlBasedComponent
				? ((HtmlBasedComponent) formParent).getStyle() : null;
		form.setVisible(false);
		if (formParent instanceof HtmlBasedComponent)
			((HtmlBasedComponent) formParent).setStyle("");
		formParent.insertBefore(grid, form.getNextSibling());
		consolidatedGrid = grid;
		consolidatedUnits = units;

		// Align compound-field bordered wrappers so their right edge matches where
		// normal inputs end in the last spanned column.
		//   width       = (N-1)*W + 160   (wrapper ends at last column's normal input right edge)
		//   marginRight = W - 296         (remaining free space; 296 = label(130) + gap(6) + maxInput(160))
		// Uses requestAnimationFrame so clientWidth is valid after layout.
		// Setting flex:'0 0 auto' + explicit width is used because the flex shorthand in the
		// inline style overrides flex-grow alone, so max-width alone does not reliably constrain.
		if (!groupedEditors.isEmpty()) {
			Clients.evalJavaScript(
				"(function() {"
				// Canvas used to measure text pixel width with the element's actual font
				+ "  var _cvs = document.createElement('canvas');"
				+ "  var _ctx = _cvs.getContext('2d');"
				+ "  function measureText(text, font) {"
				+ "    _ctx.font = font; return _ctx.measureText(text).width;"
				+ "  }"
				+ "  function sizeChild(child) {"
				// If child itself is the input (ZK renders some textboxes as bare <input>), use it directly
				+ "    var inp = (child.tagName === 'INPUT' || child.tagName === 'SELECT')"
				+ "      ? child : child.querySelector('input, select');"
				+ "    if (!inp) return;"
				+ "    var cs = getComputedStyle(inp);"
				+ "    var text = (inp.tagName === 'SELECT')"
				+ "      ? (inp.options[inp.selectedIndex] ? inp.options[inp.selectedIndex].text.trim() : '')"
				+ "      : (inp.value || '');"
				+ "    var textW = measureText(text, cs.font);"
				+ "    var padW = (parseFloat(cs.paddingLeft) || 0) + (parseFloat(cs.paddingRight) || 0);"
				+ "    var bdrW = (parseFloat(cs.borderLeftWidth) || 0) + (parseFloat(cs.borderRightWidth) || 0);"
				+ "    var btnEl = (child === inp) ? null"
				+ "      : child.querySelector('button, .z-combobox-btn, .z-combobox-button');"
				+ "    var btnW = btnEl ? btnEl.offsetWidth : (inp.tagName === 'SELECT' ? 22 : 0);"
				+ "    var contentW = Math.ceil(textW + padW + bdrW + btnW + 6);"
				+ "    var targetW = contentW;"
				// Use setProperty with 'important' so ZK widget re-init cannot override our sizes
				+ "    inp.style.setProperty('width', (targetW - btnW) + 'px', 'important');"
				+ "    inp.style.setProperty('max-width', (targetW - btnW) + 'px', 'important');"
				+ "    if (child !== inp) {"
				+ "      child.style.setProperty('width', targetW + 'px', 'important');"
				+ "      child.style.setProperty('max-width', targetW + 'px', 'important');"
				+ "    }"
				+ "    child.style.flex = '0 0 auto';"
				+ "  }"
				+ "  function initWrapper(w) {"
				+ "    var grid = w.closest('.consolidated-3col-grid');"
				+ "    if (!grid) return;"
				+ "    var W = grid.clientWidth / 3;"
				+ "    w.style.flex = '0 0 auto';"
				+ "    w.style.marginRight = Math.max(0, W - 296) + 'px';"
				+ "    Array.from(w.children).forEach(function(child) {"
				+ "      sizeChild(child);"
				// Attach live resize listener to plain text inputs only (once)
				+ "      var isChildInp = (child.tagName === 'INPUT' || child.tagName === 'SELECT');"
				+ "      var inp2 = isChildInp ? child : child.querySelector('input');"
				+ "      var btnEl2 = isChildInp ? null : child.querySelector('button, .z-combobox-btn, .z-combobox-button');"
				+ "      if (inp2 && !btnEl2 && !inp2._cvAutoSize) {"
				+ "        inp2._cvAutoSize = true;"
				+ "        inp2.addEventListener('input', function() { sizeChild(child); });"
				+ "      }"
				+ "    });"
				// Reveal after sizing is complete
				+ "    w.style.visibility = 'visible';"
				+ "  }"
				// Use MutationObserver per wrapper: fire initWrapper 150ms after ZK stops mutating the DOM.
				// Fallback setTimeout(1500) in case ZK fires no mutations at all.
				+ "  document.querySelectorAll('.consolidated-3col-grid .consolidated-compound-wrapper')"
				+ "    .forEach(function(w) {"
				+ "      var settled;"
				+ "      var obs = new MutationObserver(function() {"
				+ "        clearTimeout(settled);"
				+ "        settled = setTimeout(function() { obs.disconnect(); initWrapper(w); }, 150);"
				+ "      });"
				+ "      obs.observe(w, { subtree: true, attributes: true, childList: true, characterData: true });"
				// Start the stable-wait timer immediately; mutations will reset it
				+ "      settled = setTimeout(function() { obs.disconnect(); initWrapper(w); }, 150);"
				// Hard fallback: reveal no matter what after 1500ms
				+ "      setTimeout(function() { if (w.style.visibility !== 'visible') { obs.disconnect(); initWrapper(w); } }, 1500);"
				+ "    });"
				+ "})();"
			);
		}
	}

	/** 2026-07-06
	 * Ahmad Raza: Reverses {@link #enterConsolidated3ColLayout()} exactly.
	 * Iterates {@link #consolidatedUnits} in order, calling {@link #restoreUnit} for each
	 * captured component to move it back to its original parent cell inside the normal ZK
	 * {@link #form} Grid. The temporary 3-column grid Div is then detached and nulled, the
	 * normal form is made visible again, and any siblings hidden on entry are restored.
	 * No-op if Consolidated View is not currently active for this tab.
	 */
	public void exitConsolidated3ColLayout() {
		if (consolidatedGrid == null)
			return;

		for (Object[] quad : consolidatedUnits) {
			Component unit = (Component) quad[0];
			if (unit instanceof org.zkoss.zul.Checkbox) {
				Object originalLabel = unit.getAttribute("consolidated.checkbox.original.label");
				if (originalLabel != null) {
					((org.zkoss.zul.Checkbox) unit).setLabel((String) originalLabel);
					unit.removeAttribute("consolidated.checkbox.original.label");
				}
			}
				restoreUnit(quad);
		}
		consolidatedUnits = null;
		consolidatedGrid.detach();
		consolidatedGrid = null;
		lescoNlGroupsBuilt = false; // UI plan: the named boxes went with the grid

		if (form != null) {
			form.setVisible(true);
			Component formParent = form.getParent();
			if (formParent instanceof HtmlBasedComponent)
				((HtmlBasedComponent) formParent).setStyle(
						consolidatedFormParentOriginalStyle != null ? consolidatedFormParentOriginalStyle
								: "overflow-y: visible;");
		}
		consolidatedFormParentOriginalStyle = null;

		if (consolidatedHiddenSiblings != null) {
			for (HtmlBasedComponent sib : consolidatedHiddenSiblings)
				sib.setVisible(true);
			consolidatedHiddenSiblings = null;
		}
	}

	/**
	 * Show or hide the formContainer (Borderlayout).
	 * When restoring visibility, sends a client-side script that fires
	 * onSize_() on the Borderlayout widget after the browser has committed the
	 * new layout.
	 */
	public void setFormContainerVisible(boolean visible) {
		if (formContainer == null) return;
		formContainer.setVisible(visible);
		if (visible) {
			String uuid = formContainer.getUuid();
			org.zkoss.zk.ui.util.Clients.response(
				"consolidated-resize-" + uuid,
				new org.zkoss.zk.au.out.AuScript(
					"setTimeout(function(){" +
					"  var el = document.getElementById('" + uuid + "');" +
					"  var w = el ? zk.Widget.$(el) : null;" +
					"  if (w && w.onSize_) w.onSize_();" +
					"}, 0);"));
		}
	}

	/**
	 * Toggle the Detail Record (South) pane open or closed.
	 * Called by the "Detail Record" button in the North bar.
	 * Rebuilds the South if it was lost during a Consolidated View round-trip.
	 */
	public void toggleDetailRecord() {
		if (formContainer == null || detailPane == null) return;

		South south = formContainer.getSouth();

		// If the South was lost (e.g., after consolidated view round-trip), rebuild it.
		if (south == null) {
			south = new South();
			south.setCollapsible(true);
			south.setSplittable(true);
			south.setSclass("adwindow-gridview-detail");
			south.addEventListener(Events.ON_OPEN, this);
			south.addEventListener(Events.ON_SLIDE, this);
			south.appendChild(detailPane);
			formContainer.appendChild(south);
		}

		boolean nowOpen = !south.isVisible() || !south.isOpen();
		south.setVisible(nowOpen);
		south.setOpen(nowOpen);
		detailPane.setVisible(nowOpen);

		// When opening, activate the currently selected child tab so its grid
		// renders immediately without requiring the user to click another tab first.
		if (nowOpen) {
			IADTabpanel selected = detailPane.getSelectedADTabpanel();
			if (selected != null)
				selected.activate(true);
		}

		// Apply height preference when opening
		if (nowOpen) {
			String height = heigthDetailPane();
			if (!Util.isEmpty(height)) {
				try {
					ClientInfo browserInfo = SessionManager.getAppDesktop().getClientInfo();
					int browserHeight = browserInfo.desktopHeight;
					int prefHeight = Integer.valueOf(height.replace("px", ""));
					int topmarginpx = MSysConfig.getIntValue(
							MSysConfig.TOP_MARGIN_PIXELS_FOR_HEADER, 222);
					int maxHeight = browserHeight - topmarginpx;
					if (prefHeight <= maxHeight)
						ZKUpdateUtil.setHeight(south, Integer.toString(prefHeight) + "px");
				} catch (Exception e) {
					// ignore — harmless
				}
			}
		}
	}

	/**
	 * Called after the consolidated-mode exit response has settled in the browser.
	 * Resets the Detail Record button icon so the user can re-open it cleanly.
	 */
	public void onRestoreDetailPane() {
		// Ensure South is hidden after consolidated mode exit.
		// The user will click the ⇓ toolbar button to re-open it.
		if (formContainer != null) {
			South south = formContainer.getSouth();
			if (south != null) {
				south.setVisible(false);
				if (detailPane != null) detailPane.setVisible(false);
			}
		}
	}

	/** 2026-07-06
	 * Ahmad Raza: Called by {@link DetailPane#setConsolidatedMode(boolean, IADTabpanel)} after
	 * restoring the header tab's form content on exit from Consolidated View.
	 * South visibility (the "Detail Record" slide-tab) is controlled by
	 * {@link #toggleDetailRecord()} via the Detail Record toolbar button; this method is
	 * intentionally a no-op — the South remains hidden after exit and the user opens it
	 * via the button as usual.
	 */
	public void refreshSouthVisibility() {
		// South is intentionally hidden after consolidated mode; user opens via button.
	}

}
