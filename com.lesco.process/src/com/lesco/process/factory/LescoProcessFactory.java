package com.lesco.process.factory;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.base.IProcessFactory;
import org.compiere.process.ProcessCall;
import org.compiere.util.CLogger;

/**
 * Maps OLD Compiere process class names (still stored in AD_Process.Classname)
 * to NEW iDempiere classes. Unmapped names return null so core factories handle them.
 */
public class LescoProcessFactory implements IProcessFactory {

	private static final CLogger log = CLogger.getCLogger(LescoProcessFactory.class);

	/** old Compiere class name -> new iDempiere class */
	private static final Map<String, Class<?>> CLASS_MAP = new HashMap<>();

	static {
		// Customer Services Panel: buttons Details (1000335) and Reset (1000860) are ported, other process IDs of this class return a message
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CSPanelFilterButton", com.lesco.process.process.cs.CSPanelFilterButton.class);
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CSPanelFilterButton_DataEntry", com.lesco.process.process.cs.CSPanelFilterButtonDataEntry.class);
		// Customer Services Queue: Filter (1000417) and Show All (1000415) are ported, other process IDs of this class return a message
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CustomerServicesFilter_DataEntry", com.lesco.process.process.cs.CustomerServicesFilter.class);
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CSStateManager_DataEntry", com.lesco.process.process.cs.CSStateManagerDataEntry.class);
		// Finalized Customer Service Transactions (window 1000420): Filter (1000504) is ported; Show All (1000506, hidden) returns a message
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CustomerServicesFilter", com.lesco.process.process.cs.CustomerServicesFinalizeFilter.class);
		// Customer Services document buttons: only BI Submit (1000470) is ported, other process IDs of this class return a message
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CSStateManager", com.lesco.process.process.cs.CSStateManager.class);
		// Customer Services Panel button CP-52 (AD_Process 1001118): copies the customer into CU_NAMECONTACTS_DETAIL + CP_* and opens window 1000731
		CLASS_MAP.put("org.compiere.cs.pbl_cls_CP52Filter", com.lesco.process.process.cs.CP52Filter.class);
		// CP-52 window buttons: only Calculate Adjustment (1001359) and Submit (1001121) are ported, other process IDs of this class return a message
		CLASS_MAP.put("org.compiere.cs.CP52StateManagerDataEntry", com.lesco.process.process.cs.CP52StateManagerDataEntry.class);
		// Transaction print buttons (Customer Services Queue 1001289 and 3 more): one class, branch by AD_Process_ID; other IDs say "not yet ported"
		CLASS_MAP.put("org.compiere.cs.pbl_cls_TransReports", com.lesco.process.process.cs.TransReports.class);
		// Generic Oracle FNC_MISC_FILTER buttons (1002852 "Show Record" of WE Free Supply, also 1002846 / 1002786 / 1002798): whole class ported
		CLASS_MAP.put("org.compiere.cs.pbl_cls_MISC_FNCFilter", com.lesco.process.process.cs.MiscFncFilter.class);
		// Change MDI History windows 1001173 / 1001175: Show (1002705) and Submit (1002707)
		CLASS_MAP.put("org.compiere.cs.pbl_cls_MDICH_StateManager", com.lesco.process.process.cs.MdichStateManager.class);
		// Customer Services Panel button Print Bill (1000362): FNC_SET_REVISEDBILL + bill page in a new browser tab
		CLASS_MAP.put("org.compiere.cs.Pbl_cls_Printbill", com.lesco.process.process.cs.PrintBill.class);
		// Customer Updates Panel (window 1000340): Details (1000278) and Reset (1000885); other buttons return "not yet ported"
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_CUPanelFilter", com.lesco.process.process.cu.CUPanelFilter.class);
		// Customer Updates: Correction of Name/Contacts (window 1000341), Change of Feeder/Transformer (window 1000833)
		CLASS_MAP.put("org.compiere.lesco.CUNameContactsStateManager", com.lesco.process.process.cu.CUNameContactsStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUFTStateManager", com.lesco.process.process.cu.CUFTStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUReferenceNoStateManager", com.lesco.process.process.cu.CUReferenceNoStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUNameOwnershipStateManager", com.lesco.process.process.cu.CUNameOwnershipStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_initChangeofMutiplyingFactorSM", com.lesco.process.process.cu.pbl_cls_initChangeofMutiplyingFactorSM.class);
		CLASS_MAP.put("org.compiere.lesco.CUMultiplyingFactorStateManager", com.lesco.process.process.cu.CUMultiplyingFactorStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUTariffLoadStateManager", com.lesco.process.process.cu.CUTariffLoadStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUMiscUpdatesStateManager", com.lesco.process.process.cu.CUMiscUpdatesStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUEdGovStateManager", com.lesco.process.process.cu.CUEdGovStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_CUCorporationStateManager", com.lesco.process.process.cu.pbl_cls_CUCorporationStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUMeterServiceRentStateManager", com.lesco.process.process.cu.CUMeterServiceRentStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUFBRExemptionStateManager", com.lesco.process.process.cu.CUFBRExemptionStateManager.class);
		// Customer Updates Queue (window 1000304): Filter / Show All / Edit / View Details; Approve / Reject / Allow Edit;
		// Select All / Unselect All. Ported for Name/Contacts (doc type 9) and Feeder/Transformer (130) only
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_CustomerUpdatesFilter", com.lesco.process.process.cu.CustomerUpdatesFilter.class);
		CLASS_MAP.put("org.compiere.lesco.CUQueueStateManager", com.lesco.process.process.cu.CUQueueStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.CUStateManager", com.lesco.process.process.cu.CUStateManager.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_FinalizedCUFilter", com.lesco.process.process.cu.FinalizedCUFilter.class);
		// Step 9: Customer Occupant CNIC Entry Form (window 1001118): Filter (1002441), Submit (1002443)
		CLASS_MAP.put("org.compiere.lesco.plc_cls_CustomerOccupantEntry", com.lesco.process.process.cu.CustomerOccupantEntry.class);
		CLASS_MAP.put("org.compiere.lesco.pbl_cls_OccupantStateManager", com.lesco.process.process.cu.OccupantStateManager.class);
		// Step 9: Security Update (window 1001151 Submit 1002625) and its queue (window 1001153: Filter 1002627, Approve 1002629, Reject 1002631)
		CLASS_MAP.put("org.compiere.lesco.Pbl_cls_SecurityUpdate_StateManager", com.lesco.process.process.cu.SecurityUpdateStateManager.class);
		// Step 9: Self Purchase Meter Import (window 1001215, Import CSV 1002854)
		CLASS_MAP.put("org.compiere.cs.plc_cls_fnc_csvfile", com.lesco.process.process.cu.SelfPurchaseMeterImport.class);
		// Customer Metering: MR Control Panel Filter (1000136), Show All (1000262), DT Filter (1002731)
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_CustomerMeteringFilter", com.lesco.process.process.cm.CustomerMeteringFilter.class);
		// Customer Metering buttons (MR Control Panel, MR Keypunch, MR Pre-Enter, MR View Details, LOAD FACTOR ENTRY): whole class ported;
		// Import Softcopy (1000125) and the soft copy of Proceed (1000129) are refused (MS Access file on the user's PC)
		CLASS_MAP.put("org.compiere.apps.cm.CMStateManager", com.lesco.process.process.cm.CMStateManager.class);
		// DT MR Control Panel / DT MR Keypunch buttons: whole class from Compiere.jar, .DAT Export (1002737) / Import (1002739) as browser download / upload
		CLASS_MAP.put("org.compiere.apps.cm.DTCMStateManager", com.lesco.process.process.cm.DTCMStateManager.class);
		// MR Keypunch Import / Export MR (PITC 1001669 / 1002019, TMX 1001869 / 1001871) with browser upload / download; AMR and the unused ids are refused
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_MRImport", com.lesco.process.process.cm.pbl_cls_MRImport.class);
		// Import Data from MDM (1001163): Import 1002675; Export 1002677 returns a message
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_importDataFromMDM", com.lesco.process.process.cm.pbl_cls_importDataFromMDM.class);
		// Domestic Relief Control Panel + Keypunch Over Billing Cabinet Decision Data (1001799 - 1001811)
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_OverBillingCabinetFilter", com.lesco.process.process.cm.pbl_cls_OverBillingCabinetFilter.class);
		// Defective Meter consumption history: MR history Reconcile (1002064, also 1002062)
		CLASS_MAP.put("org.compiere.apps.cm.Pbl_cls_Reconcile_MR_History", com.lesco.process.process.cm.Pbl_cls_Reconcile_MR_History.class);
		// Generate Pre-enter Batch Wise (1001658) and Create Provisional MR Documents (1001463)
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_BatchWisePreEnterGenerator", com.lesco.process.process.cm.pbl_cls_BatchWisePreEnterGenerator.class);
		CLASS_MAP.put("org.compiere.apps.cm.pbl_cls_CreateProvisionalMRDocs", com.lesco.process.process.cm.pbl_cls_CreateProvisionalMRDocs.class);
		// MR Pre-enter Generator (Dat File) GENERATE (1001843) and MR audit file import utility IMPORT_BTN (1002136), both from Compiere.jar
		CLASS_MAP.put("org.compiere.rep.DatFileGenerator", com.lesco.process.process.cm.DatFileGenerator.class);
		CLASS_MAP.put("org.compiere.Excelfile.Pbl_cls_MR_audit_import", com.lesco.process.process.cm.Pbl_cls_MR_audit_import.class);
		// Compiere Jasper starter class name still in AD_PROCESS.CLASSNAME of the Jasper reports: no-op, iDempiere runs its own Jasper step afterwards
		CLASS_MAP.put("net.sf.compilo.report.ReportStarter", com.lesco.process.process.report.CompiereReportStarter.class);
	}

	@Override
	public ProcessCall newProcessInstance(String className) {
		if (className == null)
			return null;
		Class<?> clazz = CLASS_MAP.get(className);
		if (clazz == null)
			return null;
		try {
			return (ProcessCall) clazz.getDeclaredConstructor().newInstance();
		} catch (Exception e) {
			log.log(Level.SEVERE, "Cannot instantiate " + clazz.getName() + " for " + className, e);
			return null;
		}
	}
}
