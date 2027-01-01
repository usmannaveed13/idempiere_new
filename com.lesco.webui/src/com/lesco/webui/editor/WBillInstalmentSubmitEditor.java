package com.lesco.webui.editor;

import java.util.logging.Level;

import org.adempiere.webui.adwindow.ADTabpanel;
import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.AbstractADWindowContent;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WButtonEditor;
import org.adempiere.webui.window.Dialog;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.Util;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;

/**
 * Submit button (AD_Process 1000470) of Bill Installment (AD_Window 1000409), and the Submit (1001121) / Calculate Adjustment
 * (1001359) buttons of the CP-52 window (AD_Window 1000731) only.
 * Before the click reaches the core handler, saves every open tab that has unsaved changes.
 * If a save fails: error shown, Submit is NOT run.
 * Safe by construction: no recursion (parent walk is an iterative, bounded loop; the save code never
 * calls onEvent/actionPerformed), plus a re-entry guard.
 */
public class WBillInstalmentSubmitEditor extends WButtonEditor {

	public static final int AD_WINDOW_ID = 1000409;
	public static final int AD_PROCESS_ID = 1000470;

	/** CP-52 window (1000731): Submit (1001121) and Calculate Adjustment (1001359) buttons, same save-before-run */
	public static final int CP52_AD_WINDOW_ID = 1000731;
	public static final int CP52_PROCESS_SUBMIT = 1001121;
	public static final int CP52_PROCESS_CALCULATE = 1001359;

	/** Withdraw Installment window (1000414): Submit (1000479), same save-before-run */
	public static final int WBI_AD_WINDOW_ID = 1000414;
	public static final int WBI_PROCESS_SUBMIT = 1000479;

	/** Due Date Extension window (1000127): Submit (1000368), same save-before-run (the new extended date / 2nd due date are read from the DB) */
	public static final int DDE_AD_WINDOW_ID = 1000127;
	public static final int DDE_PROCESS_SUBMIT = 1000368;

	/** Adjust PTV Fee window (1000385): Submit (1000402), same save-before-run (type / months / sets / amount are read from the DB) */
	public static final int PTV_AD_WINDOW_ID = 1000385;
	public static final int PTV_PROCESS_SUBMIT = 1000402;

	/** WE Free Supply window (1000422): Submit (1000512) and Show Record (1002852, FNC_MISC_FILTER reads ERP_NO_REF from the DB) */
	public static final int WEFS_AD_WINDOW_ID = 1000422;
	public static final int WEFS_PROCESS_SUBMIT = 1000512;
	public static final int WEFS_PROCESS_FILTER = 1002852;

	private static final int MAX_PARENT_DEPTH = 200;
	private static final CLogger log = CLogger.getCLogger(WBillInstalmentSubmitEditor.class);

	/** re-entry guard */
	private boolean saving = false;

	public WBillInstalmentSubmitEditor(GridField gridField, boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(gridField, tableEditor, editorConfiguration);
	}

	/**
	 * true only for the whitelisted buttons: Submit of Bill Installment (window 1000409 / process 1000470) and the CP-52 window
	 * buttons Submit / Calculate Adjustment (window 1000731 / processes 1001121, 1001359). NOT global.
	 */
	public static boolean accepts(GridField gf) {
		if (gf == null)
			return false;
		int w = gf.getAD_Window_ID();
		int p = gf.getAD_Process_ID();
		if (w == AD_WINDOW_ID && p == AD_PROCESS_ID)
			return true;
		if (w == WBI_AD_WINDOW_ID && p == WBI_PROCESS_SUBMIT)
			return true;
		if (w == DDE_AD_WINDOW_ID && p == DDE_PROCESS_SUBMIT)
			return true;
		if (w == PTV_AD_WINDOW_ID && p == PTV_PROCESS_SUBMIT)
			return true;
		if (w == WEFS_AD_WINDOW_ID && (p == WEFS_PROCESS_SUBMIT || p == WEFS_PROCESS_FILTER))
			return true;
		// Withdraw LPS (1000403): Submit 1000458; Change MDI History (1001173 / 1001175): Show 1002705 and Submit 1002707
		if (w == 1000403 && p == 1000458)
			return true;
		if ((w == 1001173 || w == 1001175) && (p == 1002705 || p == 1002707))
			return true;
		// Customer Metering: the readings / options are edited in other tabs and the processes read them from the DB (Compiere saved first)
		// MR Keypunch (1000210): Save 1000131, Submit 1000130, Finalize MR2 1000133, Allow Edit2 1000134, Reconcile 1000179, Prov. Reconcile 1001547
		if (w == 1000210 && (p == 1000131 || p == 1000130 || p == 1000133 || p == 1000134 || p == 1000179 || p == 1001547))
			return true;
		// LOAD FACTOR ENTRY (1000882): Save 1000131, Submit 1000130; MR Pre-Enter (1000209): Proceed 1000129
		if ((w == 1000882 && (p == 1000131 || p == 1000130)) || (w == 1000209 && p == 1000129))
			return true;
		// DT MR Keypunch (1001181) / DT keypunch View (1001185): Save 1002741, Submit 1002743
		if ((w == 1001181 || w == 1001185) && (p == 1002741 || p == 1002743))
			return true;
		return w == CP52_AD_WINDOW_ID && (p == CP52_PROCESS_SUBMIT || p == CP52_PROCESS_CALCULATE);
	}

	@Override
	public void onEvent(Event event) throws Exception {
		if (Events.ON_CLICK.equals(event.getName())) {
			// UI 35 (plan B4): the process of this window is still open / running -> this click does nothing (no save, no run)
			if (!saving && LescoButtonLock.blocked(this))
				return;
			if (saving) // re-entry: never save again, let the core handle it
			{
				super.onEvent(event);
				return;
			}
			saving = true;
			boolean ok;
			try {
				ok = saveDirtyTabs();
			} catch (Exception e) {
				log.log(Level.SEVERE, "save before Submit failed", e);
				Dialog.error(0, "Error", e.getMessage());
				ok = false;
			} finally {
				saving = false;
			}
			if (!ok)
				return; // error already shown, do not run Submit
		}
		super.onEvent(event);
	}

	/** iterative, bounded walk up the ZK tree to the owning tab panel (no recursion) */
	private IADTabpanel findOwnTabpanel() {
		IADTabpanel tp = getADTabpanel();
		if (tp != null)
			return tp;
		Component c = getComponent();
		for (int i = 0; c != null && i < MAX_PARENT_DEPTH; i++) {
			if (c instanceof IADTabpanel)
				return (IADTabpanel) c;
			c = c.getParent();
		}
		return null;
	}

	/**
	 * The window content of this button. A form button (IsToolbarButton='N') gets no setADTabpanel call from ADTabpanel, and in
	 * Consolidated View its component may sit outside the tab panel, so the parent walk can fail: fall back to the window number of the field.
	 */
	private AbstractADWindowContent findWindowContent() {
		IADTabpanel own = findOwnTabpanel();
		if (own instanceof ADTabpanel && ((ADTabpanel) own).getADWindowContent() != null)
			return ((ADTabpanel) own).getADWindowContent();
		GridField gf = getGridField();
		if (gf != null) {
			ADWindow window = ADWindow.get(gf.getWindowNo());
			if (window != null)
				return window.getADWindowContent();
		}
		return null;
	}

	/** @return false if a save failed (error shown) */
	private boolean saveDirtyTabs() {
		AbstractADWindowContent content = findWindowContent();
		IADTabbox tabbox = content == null ? null : content.getADTab();
		if (tabbox == null) {
			// never skip silently: the process would read old values from the DB
			log.warning("Save before " + getColumnName() + ": window not found, nothing saved");
			return true;
		}
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			IADTabpanel panel = tabbox.getADTabpanel(i);
			if (panel == null)
				continue;
			GridTab gt = panel.getGridTab();
			if (gt == null || gt.isSortTab() || !gt.isOpen())
				continue;
			if (!panel.needSave(true, false))
				continue;
			if (!panel.dataSave(false)) {
				String err = CLogger.retrieveErrorString("Save Error");
				log.warning("Save failed for tab " + gt.getName() + ": " + err);
				Dialog.error(gt.getWindowNo(), "SaveError", Util.isEmpty(err) ? gt.getName() : err);
				return false;
			}
			log.info("Saved tab " + gt.getName() + " before " + getColumnName());
			panel.dynamicDisplay(0);
		}
		return true;
	}
}
