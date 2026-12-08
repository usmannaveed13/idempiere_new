package com.lesco.process.process.report;

import java.util.Properties;

import org.adempiere.util.IProcessUI;
import org.compiere.process.ProcessCall;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;
import org.compiere.util.Trx;

/**
 * Stand-in for the Compiere class <code>net.sf.compilo.report.ReportStarter</code>, which is still stored in AD_PROCESS.CLASSNAME of
 * the Jasper report processes (the database is shared with Compiere, so CLASSNAME is not changed).
 * <p>
 * It deliberately does <b>nothing</b>. iDempiere's process control (AbstractProcessCtl / ServerProcessCtl) first runs the
 * CLASSNAME of a process, and afterwards, because AD_PROCESS.JASPERREPORT is set, runs the Jasper starter
 * (<code>org.adempiere.report.jasper.ReportStarter</code>, ProcessUtil.JASPER_STARTER_CLASS) itself. Mapping the old name to the real
 * Jasper starter would therefore produce every report TWICE; with this no-op the generic Jasper step runs exactly once, with
 * AD_PROCESS.JASPERREPORT and the process parameters. No dependency on the Jasper bundle is needed.
 */
public class CompiereReportStarter implements ProcessCall {

	private static final CLogger log = CLogger.getCLogger(CompiereReportStarter.class);

	@Override
	public boolean startProcess(Properties ctx, ProcessInfo pi, Trx trx) {
		log.fine("Compiere ReportStarter class ignored for AD_Process_ID=" + pi.getAD_Process_ID()
				+ ": the Jasper report is started by iDempiere's own Jasper step");
		return true;
	}

	@Override
	public void setProcessUI(IProcessUI processUI) {
	}
}
