package com.lesco.process.factory;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.base.ICalloutFactory;
import org.compiere.model.Callout;
import org.compiere.util.CLogger;

/**
 * Maps OLD Compiere callout class names (still stored in AD_Column.Callout)
 * to NEW iDempiere callout classes. Unmapped names return null so core factories handle them.
 */
public class LescoCalloutFactory implements ICalloutFactory {

	private static final CLogger log = CLogger.getCLogger(LescoCalloutFactory.class);

	/** old Compiere callout class name -> new iDempiere callout class */
	private static final Map<String, Class<?>> CLASS_MAP = new HashMap<>();

	static {
		CLASS_MAP.put("org.compiere.cs.pbl_cls_SelectTabCallouts", com.lesco.process.callout.cs.SelectTabCallouts.class);
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CalloutsCS", com.lesco.process.callout.cs.CalloutsCS.class);
		// Customer Metering (MR Control Panel / DT MR Control Panel): only the ported methods exist
		CLASS_MAP.put("org.compiere.apps.cm.CMClientChecks", com.lesco.process.callout.cm.CMClientChecks.class);
		CLASS_MAP.put("org.compiere.apps.cm.DTCMClientChecks", com.lesco.process.callout.cm.DTCMClientChecks.class);
		CLASS_MAP.put("org.compiere.apps.cm.CalloutTest", com.lesco.process.callout.cm.CalloutTest.class);
		// Domestic Relief Control Panel: CD_CP_TAB2.IsSelected -> buttons of CD_CP_TAB3
		CLASS_MAP.put("org.compiere.apps.cm.CDClientChecks", com.lesco.process.callout.cm.CDClientChecks.class);
		// Customer Updates: Correction of Name/Contacts (1000341), Change of Feeder/Transformer (1000833); only these methods exist
		CLASS_MAP.put("org.compiere.model.NewApplicationCallout", com.lesco.process.callout.cu.NewApplicationCallout.class);
		CLASS_MAP.put("org.compiere.model.cls_Callout4CUPanel", com.lesco.process.callout.cu.cls_Callout4CUPanel.class);
		// Customer Updates Queue (window 1000304): SELECTED tick box recalculates the button counters
		CLASS_MAP.put("org.compiere.model.cls_Callout4U", com.lesco.process.callout.cu.cls_Callout4U.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_SubDivFeeder", com.lesco.process.callout.cu.pbl_cls_SubDivFeeder.class);
		// Customer Updates Panel tabs (Step 5): Tariff/Load + Meter Info meters, ED&Govt, FBR / Misc cable operator
		CLASS_MAP.put("org.compiere.mu.cls_Callout_MU", com.lesco.process.callout.cu.cls_Callout_MU.class);
		CLASS_MAP.put("org.compiere.lesco.EdGovCallouts", com.lesco.process.callout.cu.EdGovCallouts.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_SelectTabCallouts", com.lesco.process.callout.cu.pbl_cls_SelectTabCallouts.class);
	}

	@Override
	public Callout getCallout(String className, String methodName) {
		if (className == null)
			return null;
		Class<?> clazz = CLASS_MAP.get(className);
		if (clazz == null)
			return null;
		try {
			return (Callout) clazz.getDeclaredConstructor().newInstance();
		} catch (Exception e) {
			log.log(Level.SEVERE, "Cannot instantiate " + clazz.getName() + " for " + className, e);
			return null;
		}
	}
}
