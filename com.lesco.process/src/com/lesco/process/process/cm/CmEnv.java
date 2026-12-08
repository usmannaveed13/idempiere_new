package com.lesco.process.process.cm;

import java.util.Hashtable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * The part of Compiere's own <code>org.compiere.util.Env</code> (LESCO-modified, decompiled from Compiere.jar) that the MR code uses:
 * a JVM-wide cache of the billing history of a billing document (get / set / removeBillHistoryClassValue). iDempiere's Env has no such
 * methods. Same behaviour: key = billing DOC_ID, value = the Hashtable built by cls_MeterReplacementData.
 */
public final class CmEnv {

	private static final Map<Integer, Hashtable<?, ?>> BILLING_HISTORY_VAL = new ConcurrentHashMap<>();

	private CmEnv() {
	}

	@SuppressWarnings("rawtypes")
	public static Hashtable getBillHistoryClassValue(int DOC_ID) {
		return BILLING_HISTORY_VAL.get(DOC_ID);
	}

	public static void removeBillHistoryClassValue(int DOC_ID) {
		BILLING_HISTORY_VAL.remove(DOC_ID);
	}

	@SuppressWarnings("rawtypes")
	public static void setBillHistoryClassValue(int DOC_ID, Hashtable REC) {
		if (REC == null)
			BILLING_HISTORY_VAL.remove(DOC_ID); // ConcurrentHashMap takes no null (Compiere's Hashtable did not either)
		else
			BILLING_HISTORY_VAL.put(DOC_ID, REC);
	}
}
