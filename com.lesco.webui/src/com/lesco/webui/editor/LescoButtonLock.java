package com.lesco.webui.editor;

import org.adempiere.webui.adwindow.ADTabpanel;
import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.AbstractADWindowContent;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.adempiere.webui.apps.AbstractProcessDialog;
import org.adempiere.webui.editor.WButtonEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.CLogger;
import org.compiere.util.Env;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.util.Clients;

/**
 * UI 35 (31 Dec 2026), UI plan B4: a process button cannot start its process a second time while the first run is not finished.
 * <p>
 * How iDempiere runs a button: the click goes to the server, which saves and opens a process dialog (ProcessModalDialog); a LESCO
 * process without parameters starts at once and runs in a background thread with a "processing" box. The button itself is only
 * blocked in the browser until that first answer arrives (ZK autodisable of iDempiere's Button); after that it can be clicked
 * again while the process still runs (seen as double documents on a slow network, e.g. Update Security, 28 Dec).
 * <p>
 * Now: a click on a process button is ignored while a process dialog of the same window is still open (waiting for parameters or
 * running); a short note "... is still running. Please wait." is shown at the button. When the process is finished (dialog
 * closed) the button works normally again. Nothing else changes.
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = iDempiere's normal behaviour.
 */
public final class LescoButtonLock {

	public static final String SYSCONFIG = "LESCO_UI_BUTTON_LOCK";
	/** LESCO windows only (core iDempiere windows keep their normal behaviour) */
	private static final int MIN_WINDOW_ID = 1000000;
	private static final int MAX_PARENT_DEPTH = 200;
	private static final CLogger log = CLogger.getCLogger(LescoButtonLock.class);

	private LescoButtonLock() {}

	/** true for a form process button of a LESCO window that gets the lock */
	public static boolean accepts(GridField field, boolean tableEditor) {
		if (field == null || tableEditor || field.getAD_Process_ID() <= 0 || field.getAD_Window_ID() < MIN_WINDOW_ID)
			return false;
		return enabled();
	}

	static boolean enabled() {
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	/**
	 * true if this click must be ignored: a process dialog of the button's window is still open / running. Shows the note.
	 * Never throws; on any doubt the click goes through (as before).
	 */
	public static boolean blocked(WButtonEditor button) {
		try {
			if (!enabled())
				return false;
			AbstractADWindowContent content = windowContent(button);
			Component holder = content == null || content.getComponent() == null ? null : content.getComponent().getParent();
			if (holder == null)
				return false;
			for (Component c : holder.getChildren()) {
				if (c instanceof AbstractProcessDialog dialog && c.getPage() != null && (dialog.isValid() || dialog.isUILocked())) {
					String name = button.getComponent().getLabel();
					Clients.showNotification("\"" + (name == null || name.isBlank() ? button.getColumnName() : name.trim())
							+ "\" is still running. Please wait.", "warning", button.getComponent(), "end_center", 2500);
					log.info("Second click ignored: " + button.getColumnName() + " (process still open / running)");
					return true;
				}
			}
		} catch (Exception e) {
			log.warning("Button lock check failed for " + button.getColumnName() + ": " + e);
		}
		return false;
	}

	/** The window content of a button (form buttons may sit outside their tab panel in Consolidated View / testing pages) */
	private static AbstractADWindowContent windowContent(WButtonEditor button) {
		IADTabpanel tp = button.getADTabpanel();
		if (tp == null) {
			Component c = button.getComponent();
			for (int i = 0; c != null && i < MAX_PARENT_DEPTH; i++, c = c.getParent())
				if (c instanceof IADTabpanel p) {
					tp = p;
					break;
				}
		}
		if (tp instanceof ADTabpanel p && p.getADWindowContent() != null)
			return p.getADWindowContent();
		GridField gf = button.getGridField();
		ADWindow window = gf == null ? null : ADWindow.get(gf.getWindowNo());
		return window == null ? null : window.getADWindowContent();
	}
}
