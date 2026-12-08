package com.lesco.process.util.cs;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;

import org.adempiere.exceptions.AdempiereException;
import org.adempiere.util.IProcessUI;
import org.adempiere.webui.apps.AbstractProcessDialog;
import java.util.List;

import org.compiere.model.MPInstance;
import org.compiere.model.SystemProperties;
import org.compiere.util.DB;
import org.compiere.util.Ini;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;
import org.compiere.util.Env;
import org.compiere.util.Trx;

/**
 * iDempiere replacement for Compiere <code>ProcessInfo.addParameter("DOC_ID", n); ProcessInfo.startReport(reportProcessId)</code>
 * (pbl_cls_TransReports): starts the report process <code>reportProcessId</code> with the parameter DOC_ID through the normal
 * process framework (<code>WProcessCtl.process(IProcessUI, windowNo, null, pi, null)</code>), so a PrintFormat report opens in the
 * ZK report viewer and a Jasper report is shown as for any other report process. What is shown therefore depends on how the
 * AD_Process of the report is defined (nothing is changed there).
 * <p>
 * It runs inside the already running button process, so the busy dialog of that process must not be locked / unlocked a second
 * time: the dialog is wrapped in a proxy whose lockUI / unlockUI do nothing. <code>WProcessCtl.process</code> is called by
 * reflection because its signature mentions org.compiere.apps.IProcessParameter (bundle org.adempiere.ui), which this bundle
 * does not import; the class is taken from the class loader of the ZK bundle.
 */
public final class TransReportLauncher {

	private static final CLogger log = CLogger.getCLogger(TransReportLauncher.class);

	private TransReportLauncher() {
	}

	/** run the report process synchronously on the calling (process) thread; throws if it could not be started or failed */
	public static void start(ProcessInfo caller, int reportProcessId, int docId, int userId) {
		MPInstance instance = new MPInstance(Env.getCtx(), reportProcessId, 0, 0, null);
		if (!instance.save())
			throw new AdempiereException("Could not create the process instance of report process " + reportProcessId);
		// Compiere: pi.addParameter("DOC_ID", new BigDecimal(doc_id))
		instance.createParameter(10, "DOC_ID", new BigDecimal(docId)).saveEx();
		addCompiereReportParameters(instance);

		ProcessInfo pi = new ProcessInfo("Transaction report", reportProcessId, 0, 0);
		pi.setAD_PInstance_ID(instance.getAD_PInstance_ID());
		pi.setAD_User_ID(userId);
		pi.setAD_Client_ID(Env.getAD_Client_ID(Env.getCtx()));

		IProcessUI ui = caller.getProcessUI();
		int windowNo = ui instanceof AbstractProcessDialog ? ((AbstractProcessDialog) ui).getWindowNo() : 0;
		log.info("Starting report process " + reportProcessId + " DOC_ID=" + docId + " (PInstance " + instance.getAD_PInstance_ID() + ")");
		runProcess(quiet(ui), windowNo, pi);
		if (pi.isError())
			throw new AdempiereException("Report process " + reportProcessId + " failed: " + pi.getSummary());
	}

	/**
	 * ported from decompiled Compiere.jar: net.sf.compilo.report.ReportProcessor.runReport. Besides the process parameters Compiere put
	 * these values into every Jasper report: AD_Client_ID, AD_Org_ID, OU_CODE (= AD_Org_ID, the OU code is the org id),
	 * OU_TYPE and OU_ID (select OU_Type,OU_ID from tbl_md_operationunits where ou_code = AD_Org_ID) and REPORT_HOME.
	 * iDempiere's starter provides AD_CLIENT_ID (upper case), not these; they are added as extra PInstance parameters, which the starter
	 * hands to the report by name (names ending in _ID as Integer, like Compiere). A parameter that a .jrxml does not declare is ignored.
	 */
	private static void addCompiereReportParameters(MPInstance instance) {
		int org = Env.getAD_Org_ID(Env.getCtx());
		instance.createParameter(20, "AD_Client_ID", Integer.valueOf(Env.getAD_Client_ID(Env.getCtx())));
		instance.createParameter(30, "AD_Org_ID", Integer.valueOf(org));
		instance.createParameter(40, "OU_CODE", Integer.valueOf(org));
		List<Object> ou = DB.getSQLValueObjectsEx(null, "SELECT OU_Type, OU_ID FROM tbl_md_operationunits WHERE ou_code=?", org);
		if (ou != null && ou.size() >= 2 && ou.get(0) instanceof Number && ou.get(1) instanceof Number) {
			instance.createParameter(50, "OU_TYPE", Integer.valueOf(((Number) ou.get(0)).intValue()));
			instance.createParameter(60, "OU_ID", Integer.valueOf(((Number) ou.get(1)).intValue()));
		} else {
			log.warning("No OU_TYPE / OU_ID for ou_code " + org + " (Compiere printed 'No OU_TYPE and OU_ID' and went on)");
		}
		// same location as the starter's REPORT_HOME (org.compiere.report.path or <IDEMPIERE_HOME>/reports)
		String path = SystemProperties.getReportPath();
		String home = path != null ? path : Ini.getAdempiereHome() + File.separator + "reports";
		instance.createParameter(70, "REPORT_HOME", home);
	}

	/** same UI, but lockUI / unlockUI are ignored (they belong to the outer button process) */
	private static IProcessUI quiet(IProcessUI ui) {
		if (ui == null)
			return null;
		return (IProcessUI) Proxy.newProxyInstance(IProcessUI.class.getClassLoader(), new Class<?>[] { IProcessUI.class }, (proxy, method, args) -> {
			String n = method.getName();
			if (n.equals("lockUI") || n.equals("unlockUI"))
				return null;
			try {
				return method.invoke(ui, args);
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		});
	}

	/** WProcessCtl.process(IProcessUI, int, IProcessParameter, ProcessInfo, Trx) with parameter panel = null (parameters are already saved) */
	private static void runProcess(IProcessUI ui, int windowNo, ProcessInfo pi) {
		try {
			ClassLoader zk = AbstractProcessDialog.class.getClassLoader();
			Class<?> ctl = Class.forName("org.adempiere.webui.apps.WProcessCtl", true, zk);
			Class<?> para = Class.forName("org.compiere.apps.IProcessParameter", true, zk);
			Method m = ctl.getMethod("process", IProcessUI.class, int.class, para, ProcessInfo.class, Trx.class);
			m.invoke(null, ui, windowNo, null, pi, null);
		} catch (InvocationTargetException e) {
			throw new AdempiereException("Report could not be started: " + e.getCause(), e.getCause());
		} catch (ReflectiveOperationException e) {
			throw new AdempiereException("Report could not be started: " + e, e);
		}
	}
}
