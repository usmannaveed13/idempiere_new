package com.lesco.process.process.cs;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.adempiere.util.IProcessUI;
import org.compiere.model.MTable;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;
import org.compiere.util.Env;

import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cs.Cp52AccessControl;
import com.lesco.process.util.cs.Cp52ErrorDescription;
import com.lesco.process.util.cs.Cp52TrxDocument;

/**
 * Port of Compiere <code>org.compiere.cs.CP52StateManagerDataEntry</code> (E:\cs\CP52StateManagerDataEntry.java), CP-52 window
 * (AD_Window 1000731) buttons:
 * <ul>
 * <li><b>1001359 Calculate Adjustment</b> (CP_TOTALUNITS.CALCULATE_ADJUSTMENTS) - {@link #pbl_bln_CalculateAdjustmentsCP52}</li>
 * <li><b>1001121 Submit</b> (CP_BUTTONS.SUBMIT) - {@link #pbl_bln_submitCP52}</li>
 * </ul>
 * Every other AD_Process_ID of this class (1001274, 1001123 Approve, 1001125 Reject, 1001127 Allow Edit, ...) returns
 * "This button is not yet ported to iDempiere" and does nothing.
 * <p>
 * The calculation, the validations, all SQL strings, arithmetic, rounding and messages are a mechanical copy of the Compiere
 * methods (same method names, same variables). Only the framework calls were replaced:
 * <ul>
 * <li>pbl_cls_CP52Document / pbl_cls_Document / pbl_cls_DBChecks -&gt; {@link Cp52TrxDocument} (same method names)</li>
 * <li>JOptionPane warning of Submit -&gt; IProcessUI.ask ({@link #askWarning})</li>
 * <li>Pbl_cls_AccessControl -&gt; {@link Cp52AccessControl}, ErrorDescription -&gt; {@link Cp52ErrorDescription}</li>
 * <li>setCloseWindow / refreshWindow(n) -&gt; {@link ProcessWindowRefresh} / close of the window</li>
 * </ul>
 * Intended differences from Compiere: (1) everything of one run is ONE transaction (Calculate wrote through a separate
 * autocommit connection in Compiere, so a failure left partial data); (2) internal errors that Compiere swallowed (record not
 * found, access denied, FNC_SUBMIT_CP_52 returned 0 / threw) are shown to the user; (3) the "RtnError: " prefix of the Compiere
 * result is not used, the error is shown as an iDempiere error with the same text; (4) the record id is resolved to
 * CU_NAMECONTACTS_DETAIL_ID from the tab the button was clicked in (Compiere's consolidated view passed it directly).
 */
public class CP52StateManagerDataEntry extends SvrProcess
{
	public static final int PROCESS_CP52_SUBMIT = 1001121;
	public static final int PROCESS_CP52_CALCULATE = 1001359;
	private static final String DETAIL_TABLE = "CU_NAMECONTACTS_DETAIL";

	private String m_pvt_str_Errors;
	int 		m_int_table_id,m_int_recID , m_int_ou_id;
	String 		m_str_TableName;
	ProcessInfo m_obj_pi;
	int 		m_int_pid;
	String m_ErrorMsg="";
	String str_ErrorList="";
	ArrayList<Integer> obj_ErrorList;
	String str_ErrorList1 = "";
	public int 	m_User_ID = 0;
	private boolean m_bln_cancelled = false;

	@Override
	protected void prepare()
	{
	}

	@Override
	protected String doIt() throws Exception
	{
		Cp52ErrorDescription.pbl_bln_PrepareErrors();
		m_obj_pi 		= getProcessInfo();
		m_int_pid 		= m_obj_pi.getAD_Process_ID();
		m_int_table_id	= getTable_ID();
		m_int_recID 	= getRecord_ID();
		m_User_ID = getAD_User_ID();
		if (log.isLoggable(Level.INFO))
			log.info("CP-52 button pid=" + m_int_pid + " table=" + m_int_table_id + " Record_ID=" + m_int_recID + " user=" + m_User_ID);

		if (m_int_pid != PROCESS_CP52_SUBMIT && m_int_pid != PROCESS_CP52_CALCULATE)
			return "This button is not yet ported to iDempiere"; // Compiere: the other branches are not part of this port

		Cp52TrxDocument obj_UserDoc = new Cp52TrxDocument();
		if (!obj_UserDoc.pbl_bln_StartTransaction())
			throw new AdempiereException("CP-52: the transaction could not be started. " + (obj_UserDoc.getSqlError() == null ? "" : obj_UserDoc.getSqlError()));
		boolean finished = false;
		try
		{
			// OU of the user (was pbl_cls_CSDocument query; 0 when it fails)
			String str_query = " SELECT UUSR_OU_ID_REF FROM TBL_USERS  WHERE UUSR_ID = "+m_User_ID +" AND " +
					 " uusr_doc_id_ref = (select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = "+m_User_ID+")";
			try
			{
				obj_UserDoc.prt_vid_setQuery(str_query);
				m_int_ou_id = Integer.parseInt(obj_UserDoc.pbl_bln_executeQuery(1));
			}
			catch(Exception ex)
			{
				m_int_ou_id = 0;
			}

			// Compiere (consolidated view): int_ParentLinkID = m_int_recID. Here: resolved from the clicked tab.
			int int_ParentLinkID = resolveDetailId(obj_UserDoc);
			m_int_recID = int_ParentLinkID;

			String result = (m_int_pid == PROCESS_CP52_SUBMIT) ? submit(obj_UserDoc, int_ParentLinkID) : calculate(obj_UserDoc, int_ParentLinkID);
			finished = true;
			return result;
		}
		catch (AdempiereException e)
		{
			throw e; // finally rolls back
		}
		catch (Exception e)
		{
			log.log(Level.SEVERE, "CP-52 button " + m_int_pid + " failed", e);
			String text = e.getMessage() != null ? e.getMessage() : e.toString();
			if (obj_UserDoc.getSqlError() != null)
				text += " " + obj_UserDoc.getSqlError();
			throw new AdempiereException("CP-52 could not be completed, nothing was saved. " + text, e);
		}
		finally
		{
			if (!finished)
				obj_UserDoc.pbl_bln_RollbackTransaction(); // no-op when already committed / rolled back
		}
	}

	/**
	 * Record_ID of the tab the button is in -> CU_NAMECONTACTS_DETAIL_ID. Tab key columns of window 1000731 are <TABLE>_ID, so for any
	 * tab but the first one the detail id is read from that row (same lookup as the commented-out line 82 of the Compiere class).
	 */
	private int resolveDetailId(Cp52TrxDocument doc)
	{
		int rec = getRecord_ID();
		int tableId = getTable_ID();
		if (rec <= 0 || tableId <= 0)
			throw new AdempiereException("CP-52: the record could not be determined (Table_ID=" + tableId + ", Record_ID=" + rec + "). Save the record and try again.");
		String table = MTable.getTableName(getCtx(), tableId);
		if (table == null || !table.matches("[A-Za-z0-9_]+"))
			throw new AdempiereException("CP-52: unknown table for the button (Table_ID=" + tableId + ")");
		if (DETAIL_TABLE.equalsIgnoreCase(table))
			return rec;
		int id = 0;
		try
		{
			doc.prt_vid_setQuery("SELECT CU_NAMECONTACTS_DETAIL_ID FROM " + table + " WHERE " + table + "_ID = " + rec);
			id = Integer.parseInt(doc.pbl_bln_executeQuery(1));
		}
		catch (Exception e)
		{
			id = 0;
		}
		if (id <= 0)
			throw new AdempiereException("CP-52: CU_NAMECONTACTS_DETAIL_ID could not be found for " + table + " Record_ID=" + rec
					+ (doc.getSqlError() == null ? "" : " (" + doc.getSqlError() + ")"));
		return id;
	}

	/** was the 1001121 branch of doIt */
	private String submit(Cp52TrxDocument obj_UserDoc, int int_ParentLinkID)
	{
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_detail","Select * from cu_namecontacts_detail where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_CATEGORY","Select * from CP_CATEGORY where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_WAPDAEMPLOYEE","Select * from CP_WAPDAEMPLOYEE where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_CURRENTMETERINFO","Select * from CP_CURRENTMETERINFO where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_TOTALUNITS","Select * from CP_TOTALUNITS where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_SUBSIDIES_ADJUSTEMENTS","Select * from CP_SUBSIDIES_ADJUSTEMENTS where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_TRAN_PREAPPR","Select * from CP_TRAN_PREAPPR where cu_namecontacts_detail_id="+int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CP_BUTTONS","Select * from CP_BUTTONS where cu_namecontacts_detail_id="+int_ParentLinkID);

		boolean bln_InsertResult = this.pbl_bln_submitCP52(obj_UserDoc);
		if (bln_InsertResult && obj_UserDoc.getSqlError() == null)
		{
			if (!obj_UserDoc.pbl_bln_CommitTransaction())
				throw new AdempiereException("CP-52 Submit: commit failed, nothing was saved. " + (obj_UserDoc.getSqlError() == null ? "" : obj_UserDoc.getSqlError()));
			m_ErrorMsg="Record Submitted Successfully !";
			refreshAfter(true);
			return m_ErrorMsg;
		}

		obj_UserDoc.pbl_bln_RollbackTransaction();
		if (m_bln_cancelled)
			return "CP-52 was not submitted (warnings not confirmed). Nothing was saved.";
		// Compiere: str_ErrorList + RtnError (or nothing at all / NullPointerException); here always a message
		if (obj_ErrorList != null)
		{
			for (int i=0;i<obj_ErrorList.size();i++)
			{
				str_ErrorList += "\n" + Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(Integer.parseInt(obj_ErrorList.get(i).toString()));
			}
		}
		throw new AdempiereException(failureText(str_ErrorList, "CP-52 Submit failed (FNC_SUBMIT_CP_52 returned 0)", obj_UserDoc));
	}

	/** was the 1001274 / 1001359 branch of doIt (only 1001359 is routed here) */
	private String calculate(Cp52TrxDocument obj_UserDoc, int int_ParentLinkID)
	{
		boolean bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CP_TOTALUNITS","Select * from CP_TOTALUNITS where cu_namecontacts_detail_id="+int_ParentLinkID);
		if (bln_IsAdded){
			bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CP_TOTALUNITS_CHARGED","Select * from CP_TOTALUNITS_CHARGED where cu_namecontacts_detail_id="+int_ParentLinkID);
		}
		if (bln_IsAdded){
			bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CP_TOTALUNITS_CHECK","SELECT SUM(NVL(UNITS_CHARGED_OFFPEAK_KWH,0)) + SUM(NVL(KWH_ADJ_OP,0))  AS OFFPEAK_KWH_TOTAL , SUM(NVL(UNITS_CHARGED_PEAK_KWH,0)) + SUM(NVL(KWH_ADJ_P,0)) AS PEAK_KWH_TOTAL ,SUM(NVL(UNITS_CHARGED_OFFPEAK_KVARH,0)) + SUM(NVL(KVARH_ADJ_OP,0))   AS OFFPEAK_KVARH_TOTAL ,SUM(NVL(UNITS_CHARGED_PEAK_KVARH,0)) + SUM(NVL(KVARH_ADJ_P,0)) AS PEAK_KVARH_TOTAL ,   SUM(NVL(UNITS_CHARGED_OFFPEAK_MDI,0))+  SUM(NVL(MDI_ADJ_OP,0))  AS MDI_CHARGED_OP , SUM(NVL(UNITS_CHARGED_PEAK_MDI,0))+  SUM(NVL(MDI_ADJ_P,0))  AS MDI_CHARGED_P   FROM  CP_TOTALUNITS_CHARGED WHERE  CU_NAMECONTACTS_DETAIL_ID ="+int_ParentLinkID);
		}
		if (bln_IsAdded){
			bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CP_CATEGORY","SELECT *   FROM CP_CATEGORY where cu_namecontacts_detail_id="+int_ParentLinkID);
		}
		if (!bln_IsAdded)
			throw new AdempiereException("Records Missing" + (obj_UserDoc.getSqlError() == null ? "" : " (" + obj_UserDoc.getSqlError() + ")"));

		obj_UserDoc.prt_vid_setQuery ("Select connection_type from CP_TOTALUNITS where cu_namecontacts_detail_id="+int_ParentLinkID ) ;
		int int_connection_type = Integer.parseInt(obj_UserDoc.pbl_bln_executeQuery(1) );
		System.out.print( "int_connection_type is ****** "+int_connection_type);
		boolean bln_InsertResult = pbl_bln_CalculateAdjustmentsCP52(obj_UserDoc,int_ParentLinkID);
		if (bln_InsertResult && obj_UserDoc.getSqlError() == null)
		{
			if (!obj_UserDoc.pbl_bln_CommitTransaction())
				throw new AdempiereException("CP-52 Calculate Adjustment: commit failed, nothing was saved. " + (obj_UserDoc.getSqlError() == null ? "" : obj_UserDoc.getSqlError()));
			m_ErrorMsg="Adjustments Calculated Successfully !";
			refreshAfter(false);
			return m_ErrorMsg;
		}
		obj_UserDoc.pbl_bln_RollbackTransaction(); // Compiere could not undo its writes here, we can
		str_ErrorList = str_ErrorList1;
		throw new AdempiereException(failureText(str_ErrorList, "CP-52 Calculate Adjustment failed", obj_UserDoc));
	}

	/** error text: Compiere's own message first; then the internal error text (Compiere showed nothing); then the SQL error */
	private String failureText(String compiereText, String fallback, Cp52TrxDocument doc)
	{
		String text = compiereText == null ? "" : compiereText.trim();
		if (text.length() == 0)
			text = m_pvt_str_Errors != null ? m_pvt_str_Errors : fallback;
		if (doc.getSqlError() != null)
			text += " [" + doc.getSqlError() + "]";
		return text;
	}

	/** was setCloseWindow / refreshWindow(n): reload the tabs of the window the button was clicked in (Submit also closes it) */
	private void refreshAfter(boolean closeWindow)
	{
		try
		{
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
			if (closeWindow)
				BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_ErrorMsg);
		}
		catch (Exception e)
		{
			log.log(Level.WARNING, "CP-52 window refresh failed", e);
		}
	}

	/**
	 * was JOptionPane.showConfirmDialog(..., warn_msg, "Warning..........", YES_NO_OPTION): ask the user through the process UI and wait
	 * for the answer (the process runs in a background thread). No UI: the warning text is returned as an error and Submit is aborted.
	 */
	private boolean askWarning(String warn_msg)
	{
		IProcessUI ui = getProcessInfo().getProcessUI();
		if (ui == null)
			throw new AdempiereException(warn_msg.trim());
		final boolean[] answer = { false };
		final CountDownLatch latch = new CountDownLatch(1);
		ui.ask(warn_msg + "\n\nContinue with Submit?", result -> {
			answer[0] = Boolean.TRUE.equals(result);
			latch.countDown();
		});
		try
		{
			if (!latch.await(10, TimeUnit.MINUTES))
				return cancel("no answer to the warnings");
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
			return cancel("interrupted");
		}
		return answer[0] ? true : cancel("not confirmed");
	}

	private boolean cancel(String why)
	{
		m_bln_cancelled = true;
		m_pvt_str_Errors = "CP-52 Submit cancelled (" + why + ")";
		return false;
	}

	// ====================================================================================================
	// The methods below are copied from E:\cs\CP52StateManagerDataEntry.java (see class comment for the replaced calls)
	// ====================================================================================================

	// ---- Calculate Adjustments CP-52, Compiere lines 509-4215 ----
	public boolean pbl_bln_CalculateAdjustmentsCP52(Cp52TrxDocument p_obj_UserData, int p_recID){
		//		String str_UnitsAdjusted= "";
		String str_No_of_Months = "";
		//		String str_UnitsCharged = "";
		String str_UnitsAdjustedOffPeak_KWH = "";
		String str_UnitsAdjustedOffPeak_KVARH = "";
		String str_UnitsAdjustedOffPeak_MDI = "";
		String str_UnitsAdjustedPeak_KWH = "";
		String str_UnitsAdjustedPeak_KVARH = "";
		String str_UnitsAdjustedPeak_MDI = "";
		String str_UnitsChargedOffPeak_KWH = "";
		String str_UnitsChargedOffPeak_KVARH = "";
		String str_UnitsChargedOffPeak_MDI = "";
		String str_UnitsChargedPeak_KWH = "";
		String str_UnitsChargedPeak_KVARH = "";
		String str_UnitsChargedPeak_MDI = "";
		// ----------- for netmetering 
		String str_UnitsAdjustedOffPeak_KWH_NM = "";
		String str_UnitsAdjustedOffPeak_KVARH_NM = "";
		String str_UnitsAdjustedOffPeak_MDI_NM = "";
		String str_UnitsAdjustedPeak_KWH_NM = "";
		String str_UnitsAdjustedPeak_KVARH_NM = "";
		String str_UnitsAdjustedPeak_MDI_NM = "";
		String str_cta_id_Ref ="";
		int int_cta_id_Ref = 0 ;
		int int_setno = 0 ;
		String str_setno = "" ;

		
		
//		System.out.println("m_User_ID is **********88 "+m_User_ID);
//		System.out.println("m_int_ou_id is ***********88 "+m_int_ou_id);
				
//		if (p_obj_UserData.pbl_bln_isNextRowAvailable("CP_CURRENTMETERINFO")){
//			str_setno = p_obj_UserData.pbl_str_getData("CP_CURRENTMETERINFO","SETNO");
//		}


		int int_BillCycID = 0;	
		if (p_obj_UserData.pbl_bln_isNextRowAvailable("CP_TOTALUNITS")){
		
		if (m_int_ou_id >= 9001 && m_int_ou_id <= 9020)	{
			if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED") !=null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED").equals("0"))
					||
					p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTEDNM") !=null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTEDNM").equals("0"))
					)
			{
			double douUnits = 	Math.abs(Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED")));
			
			  if ( douUnits > 500){
				  str_ErrorList1 = "This user can not Adjust more then 500 Units ";
					System.out.println(" This user can not Adjust more then 500 Units  " +str_ErrorList1 ) ;
					//				ADialog.error(1,null,"Plz Enter Units Adjusted");
					return false;
				  
			  }
			  
			
			}
			
		}	
			
			
			
			if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED") !=null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED").equals("0"))
					||
					p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTEDNM") !=null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTEDNM").equals("0"))
					)
			{
//								str_UnitsAdjusted= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED");

				str_cta_id_Ref= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF");
				System.out.println("@@@@@@@@@@@@@@@@ IS_CTA_ID_REF==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF"));

				int_cta_id_Ref = Integer.parseInt(str_cta_id_Ref) ;

				System.out.println("@@@@@@@@@@@@@@@@ TOTAL_UNIT_ADJUSTED==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED"));
				System.out.println("@@@@@@@@@@@@@@@@ TOTAL_UNIT_ADJUSTEDNM  net metering ==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTEDNM"));

				str_UnitsAdjustedOffPeak_KWH= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KWH");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KWH"));



				str_UnitsAdjustedOffPeak_KVARH= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KVARH");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KVARH"));

				str_UnitsAdjustedOffPeak_MDI= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_MDI");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_MDI"));

				str_UnitsAdjustedPeak_KWH= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KWH");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KWH"));

				str_UnitsAdjustedPeak_KVARH= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KVARH");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KVARH"));

				str_UnitsAdjustedPeak_MDI= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_MDI");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_MDI"));

				// net metering 

				str_UnitsAdjustedOffPeak_KWH_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KWHNM");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_KWH_NM  1===    "+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KWHNM"));



				str_UnitsAdjustedOffPeak_KVARH_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KVARHNM");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_KVARH_NM 1==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_KVARHNM"));

				str_UnitsAdjustedOffPeak_MDI_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_MDINM");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedOffPeak_MDI_NM 1==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_OFFPEAK_MDINM"));

				str_UnitsAdjustedPeak_KWH_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KWHNM");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedPeak_KWH_NM 1=== "+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KWHNM"));

				str_UnitsAdjustedPeak_KVARH_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KVARHNM");
				System.out.println("@@@@@@@@@@@@@@@@ str_UnitsAdjustedPeak_KVARH_NM 1==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_KVARHNM"));

				str_UnitsAdjustedPeak_MDI_NM= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_MDINM");
				System.out.println("@@@@@@@@@@@@@@@@   str_UnitsAdjustedPeak_MDI_NM 1==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_ADJUSTED_PEAK_MDINM"));




			}else
			{
				if (str_cta_id_Ref.equals("1")){
				str_ErrorList1 = "Plz Enter Units Adjusted";
				System.out.println(" str_ErrorList1 units charged  12     " +str_ErrorList1 ) ;
				//				ADialog.error(1,null,"Plz Enter Units Adjusted");
				return false;	
			    }
			}

			// Added Here By Abdul Qayyum 6/1/2015

			int unitsAdjusted = Integer.parseInt(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED"));
			System.out.println("Total Units Adjustments ............ ");

			if (unitsAdjusted  < 0)  
			{
				if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED") != null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED").equals("0")))
				{

					str_cta_id_Ref= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF");
					System.out.println("@@@@@@@@@@@@@@@@ 2 IS_CTA_ID_REF==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF"));	



					//				str_UnitsCharged = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED");
					System.out.println("@@@@@@@@@@@@@@@@ UNITS CHARGED==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED"));

					str_UnitsChargedOffPeak_KWH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KWH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KWH"));

					str_UnitsChargedOffPeak_KVARH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KVARH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KVARH"));

					str_UnitsChargedOffPeak_MDI = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_MDI");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_MDI"));

					str_UnitsChargedPeak_KWH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KWH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KWH"));

					str_UnitsChargedPeak_KVARH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KVARH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KVARH"));

					str_UnitsChargedPeak_MDI = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_MDI");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_MDI"));


				}
//				else
//				{    if ( !str_cta_id_Ref.equals("1") || unitsAdjusted != 0 ){
//					 
//					
//					str_ErrorList1 = "Plz Enter Units Charged";
//					System.out.println(" str_ErrorList1 units charged  11     " +str_ErrorList1 ) ;
//					//				ADialog.error(1,null,"Plz Enter Units Charged");
//
//					return false;
//					
//				}
//			  }
			}

			// adding here by aq


			if (unitsAdjusted  > 0) 
			{
				if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED") != null )
				{

					str_cta_id_Ref= p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF");
					System.out.println(" @@@@@@@@@@@@@@@@ 3 IS_CTA_ID_REF==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","IS_CTA_ID_REF"));		


					//				str_UnitsCharged = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED");
					System.out.println("@@@@@@@@@@@@@@@@ UNITS CHARGED==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED"));

					str_UnitsChargedOffPeak_KWH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KWH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KWH"));

					str_UnitsChargedOffPeak_KVARH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KVARH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_KVARH"));

					str_UnitsChargedOffPeak_MDI = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_MDI");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedOffPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_OFFPEAK_MDI"));

					str_UnitsChargedPeak_KWH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KWH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_KWH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KWH"));

					str_UnitsChargedPeak_KVARH = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KVARH");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_KVARH==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_KVARH"));

					str_UnitsChargedPeak_MDI = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_MDI");
					System.out.println("@@@@@@@@@@@@@@@@ str_UnitsChargedPeak_MDI==="+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED_PEAK_MDI"));


				}
//				else
//				{
//					if (!str_cta_id_Ref.equals("1") || unitsAdjusted != 0){
//
//						str_ErrorList1 = "Plz Enter Units Charged";
//						System.out.println(" str_ErrorList1 units charged 1     " +str_ErrorList1 ) ;
//						//				ADialog.error(1,null,"Plz Enter Units Charged");
//						return false;
//
//					}
//					}
			}
			// ending here 

			if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS") != null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS").equals("0")))
			{
				str_No_of_Months = p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS");
				System.out.println("@@@@@@@@@@@@@@@@  NOOFMONTHS===  2 ----  "+p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS"));
			}else
			{
				str_ErrorList1 = "Plz Enter No of Months";
				System.out.println(" str_ErrorList1  NO of month    " +str_ErrorList1 ) ;
				//				ADialog.error(1,null,"Plz Enter No of Months");
				return false;
			}
			if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","BILLING_MONTH") != null && !(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","BILLING_MONTH").equals("0")))
			{
				int_BillCycID = Integer.parseInt(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","BILLING_MONTH"));
				System.out.println("@@@@@@@@@@@@@@@@ int_BillCycID==="+int_BillCycID+"+++++");;
			}else
			{
				str_ErrorList1 = "Plz Enter Billing Month";
				System.out.println(" str_ErrorList1  Billing Month     " +str_ErrorList1 ) ;
				//				ADialog.error(1,null,"Plz Enter Billing Month");
				return false;
			}
			
			
			int int_No_of_Months  = 0;
			int int_UnitsAdjustedOffPeak_KWH = 0;
			int int_UnitsAdjustedOffPeak_KVARH = 0;
			int int_UnitsAdjustedOffPeak_MDI = 0;
			int int_UnitsAdjustedPeak_KWH = 0;
			int int_UnitsAdjustedPeak_KVARH = 0;
			int int_UnitsAdjustedPeak_MDI = 0;
			int int_UnitsChargedOffPeak_KWH = 0;
			int int_UnitsChargedOffPeak_KVARH = 0;
			int int_UnitsChargedOffPeak_MDI = 0;
			int int_UnitsChargedPeak_KWH = 0;
			int int_UnitsChargedPeak_KVARH = 0;
			int int_UnitsChargedPeak_MDI = 0;


			// Adding for net metering   str_cta_id_Ref

			int int_UnitsAdjustedOffPeak_KWH_NM = 0;
			int int_UnitsAdjustedOffPeak_KVARH_NM = 0;
			int int_UnitsAdjustedOffPeak_MDI_NM = 0;
			int int_UnitsAdjustedPeak_KWH_NM = 0;
			int int_UnitsAdjustedPeak_KVARH_NM = 0;
			int int_UnitsAdjustedPeak_MDI_NM = 0;
			// iDempiere: no units adjusted / charged entered -> str_cta_id_Ref stays "" and Compiere crashed here with
			// NumberFormatException (For input string: ""). Show Compiere's own message instead; nothing is saved either way.
			if (str_cta_id_Ref == null || str_cta_id_Ref.trim().isEmpty()) {
				str_ErrorList1 = "Plz Enter Units Adjusted";
				return false;
			}
			int_cta_id_Ref =   Integer.parseInt(str_cta_id_Ref) ;


			int int_total_adj_kwh_Offpeak = 0 ;
			int int_total_adj_kvarh_Offpeak = 0 ;
			int int_total_adj_mdi_Offpeak = 0 ;
			
			int int_total_adj_kwh_peak = 0 ;
			int int_total_adj_kvarh_peak = 0 ;
			int int_total_adj_mdi_peak = 0 ;


			try{
				//				int_UnitsAdjusted = Integer.parseInt(str_UnitsAdjusted);
				int_No_of_Months  = Integer.parseInt(str_No_of_Months);
				//				int_Parent_ID = Integer.parseInt(str_Parent_ID);
				//				int_UnitsCharged  = Integer.parseInt(str_UnitsCharged);
				
				
				
				
				
				
				int_total_adj_kwh_Offpeak = Integer.parseInt(str_UnitsAdjustedOffPeak_KWH);
				int_total_adj_kvarh_Offpeak = Integer.parseInt(str_UnitsAdjustedOffPeak_KVARH);
				int_total_adj_mdi_Offpeak = Integer.parseInt(str_UnitsAdjustedOffPeak_MDI);
				
				int_total_adj_kwh_peak = Integer.parseInt(str_UnitsAdjustedPeak_KWH);
				int_total_adj_kvarh_peak = Integer.parseInt(str_UnitsAdjustedPeak_KVARH);
				int_total_adj_mdi_peak = Integer.parseInt(str_UnitsAdjustedPeak_MDI);
												
				System.out.println("str_UnitsChargedOffPeak_KWH is "+str_UnitsChargedOffPeak_KWH);
				int_UnitsChargedOffPeak_KWH = Integer.parseInt(str_UnitsChargedOffPeak_KWH);
				System.out.println("int_UnitsChargedOffPeak_KWH is "+int_UnitsChargedOffPeak_KWH);
				int_UnitsChargedOffPeak_KVARH = Integer.parseInt(str_UnitsChargedOffPeak_KVARH);
				int_UnitsChargedOffPeak_MDI = Integer.parseInt(str_UnitsChargedOffPeak_MDI);
				int_UnitsChargedPeak_KWH = Integer.parseInt(str_UnitsChargedPeak_KWH);
				int_UnitsChargedPeak_KVARH = Integer.parseInt(str_UnitsChargedPeak_KVARH);
				int_UnitsChargedPeak_MDI = Integer.parseInt(str_UnitsChargedPeak_MDI);



			}catch(Exception p_obj_ex){
				System.out.println("Parsing Exception @ pvt_bln_CalculateAdjustmentsCP52....");
				p_obj_ex.printStackTrace();
			}	

			if (int_cta_id_Ref == 1 ){

				try{
					//				int_UnitsAdjusted = Integer.parseInt(str_UnitsAdjusted);
					int_No_of_Months  = Integer.parseInt(str_No_of_Months);
					//				int_Parent_ID = Integer.parseInt(str_Parent_ID);
					//				int_UnitsCharged  = Integer.parseInt(str_UnitsCharged);



					System.out.println("  str_UnitsAdjustedOffPeak_KWH_NM ******__1____ "+str_UnitsAdjustedOffPeak_KWH_NM) ;
					System.out.println(" str_UnitsAdjustedOffPeak_KVARH_NM ******__1____ "+str_UnitsAdjustedOffPeak_KVARH_NM) ;
					System.out.println(" str_UnitsAdjustedOffPeak_MDI_NM ******___1___ "+str_UnitsAdjustedOffPeak_MDI_NM) ;

					System.out.println(" str_UnitsAdjustedPeak_KWH_NM ******___1___ "+str_UnitsAdjustedPeak_KWH_NM) ;
					System.out.println(" str_UnitsAdjustedPeak_KVARH_NM ******_1_____ "+str_UnitsAdjustedPeak_KVARH_NM) ;
					System.out.println(" str_UnitsAdjustedPeak_MDI_NM ******___1___ "+str_UnitsAdjustedPeak_MDI_NM) ;


					int_UnitsAdjustedOffPeak_KWH_NM = Integer.parseInt(str_UnitsAdjustedOffPeak_KWH_NM);
					int_UnitsAdjustedOffPeak_KVARH_NM = Integer.parseInt(str_UnitsAdjustedOffPeak_KVARH_NM);
					int_UnitsAdjustedOffPeak_MDI_NM = Integer.parseInt(str_UnitsAdjustedOffPeak_MDI_NM);
					int_UnitsAdjustedPeak_KWH_NM = Integer.parseInt(str_UnitsAdjustedPeak_KWH_NM);
					int_UnitsAdjustedPeak_KVARH_NM = Integer.parseInt(str_UnitsAdjustedPeak_KVARH_NM);
					int_UnitsAdjustedPeak_MDI_NM = Integer.parseInt(str_UnitsAdjustedPeak_MDI_NM);

					System.out.println("  int_UnitsAdjustedOffPeak_KWH_NM ******__1____ "+int_UnitsAdjustedOffPeak_KWH_NM) ;
					System.out.println(" int_UnitsAdjustedOffPeak_KVARH_NM ******__1____ "+int_UnitsAdjustedOffPeak_KVARH_NM) ;
					System.out.println(" int_UnitsAdjustedOffPeak_MDI_NM ******___1___ "+int_UnitsAdjustedOffPeak_MDI_NM) ;

					System.out.println(" int_UnitsAdjustedPeak_KWH_NM ******___1___ "+int_UnitsAdjustedPeak_KWH_NM) ;
					System.out.println(" int_UnitsAdjustedPeak_KVARH_NM ******_1_____ "+int_UnitsAdjustedPeak_KVARH_NM) ;
					System.out.println(" int_UnitsAdjustedPeak_MDI_NM ******___1___ "+int_UnitsAdjustedPeak_MDI_NM) ;

					//				 int_cta_id_Ref = Integer.parseInt(str_cta_id_Ref); 

					System.out.println("  CTA befor condation is "+int_cta_id_Ref) ;

				}catch(Exception p_obj_ex){
					System.out.println(" Parsing Exception @ pvt_bln_CalculateAdjustmentsCP52 in cta portion ....");
					p_obj_ex.printStackTrace();
				}




			}


          System.out.println("No of month  ***** @@@@@@@@@@@@@@@@@@     "+  int_No_of_Months ) ;
          System.out.println("No of month  ***** @@@@@@@@@@@@@@@@@@     "+  int_No_of_Months ) ;
          
          
          int p_custID = 0;
			
          p_obj_UserData.pbl_bln_addNewTable("cu_namecontacts_detail","select * from cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+p_recID);			
			if (p_obj_UserData.pbl_bln_isNextRowAvailable("cu_namecontacts_detail"))
			{
				p_custID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_namecontacts_detail","CUSTOMERID"));
			}

			String str_billcyc = 	" select ca_billcyc_id_ref From tbl_md_customeraccount where ca_cust_id_ref =  "+p_custID ; 
			   p_obj_UserData.prt_vid_setQuery(str_billcyc) ;
			   int int_billcyc = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1) );
			   if (int_billcyc < int_BillCycID ) {
					str_ErrorList1 = "Advance adjustments not allow.";				
					return false;
			   } 
//            CHANGE IN PROGRESS ALLOWING CP-52  IF LIST OF MONTHS OPEN THEN NOT BE BE ALLOWING SOME CASE  
			
//			2009810,2009822,9115001,9114999,8139249,8198654,
//			8523991,2009893,8435951,8410620,9632844,8139086,8314530,8139255
//			if (int_No_of_Months>13 || int_No_of_Months<=0)
			System.out.print("p_custID  is ........777777777777........... "+p_custID);
			System.out.println("int_BillCycID is ((()))) ." +
					" need to allow in list of months if list open more then previoiuse 24 months " +
					" (work in progress)  >>>>>>   "+int_BillCycID) ;
		 int int_count = 0 ;
//		 boolean isTureC = false;
          if (int_No_of_Months>24 || int_No_of_Months<=0)
			{
//        	String str_count =  " select count(*) From tbl_allow_adj_more24Months where cid =  "+p_custID+" ";
//        	p_obj_UserData.prt_vid_setQuery(" select count(*) From tbl_allow_adj_more24Months where cid =  "+p_custID+" ");
         p_obj_UserData.prt_vid_setQuery(" SELECT COUNT(*) FROM TBL_ALLOW_SPECIAL_ADJUSTMENTS WHERE ASA_STATUS = 0 AND ASA_CUST_ID_REF =   "+p_custID+" ");
         int_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));       	
        	if ( int_count == 0){
          		str_ErrorList1 = "No of Months must be between 1-24";
				return false;
        	  } 
			} 
        
          p_obj_UserData.prt_vid_setQuery(" SELECT COUNT(*) FROM TBL_ALLOW_SPECIAL_ADJUSTMENTS WHERE ASA_STATUS = 0 AND ASA_CUST_ID_REF =   "+p_custID+" ");
          int_count = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
          if ( int_count == 0){
        	  int int_checkBilcyc = 0 ; String str_monthCheck = "";
        	  p_obj_UserData.prt_vid_setQuery(" SELECT BILLCYC_ID, TO_CHAR(BILLCYC_MONTH,'Mon YYYY') FROM LESCOPROD.TBL_MD_BILLINGCYCLES WHERE BILLCYC_ID = ( SELECT BILLCYC_ID-23 FROM LESCOPROD.TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 )");
        	  int_checkBilcyc = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));  
        	  str_monthCheck = p_obj_UserData.pbl_bln_executeQuery(2);
        	  if (int_BillCycID < int_checkBilcyc ) {
        		  str_ErrorList1 = "You can't select a month earlier than "+str_monthCheck+" ";
  				return false;
        	  }
            }
          
          int_count= 0;
 
			//.................. by AQ ....................................
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
			System.out.println("...................... ..................");
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");

			double	meterRent = 0;
			double serviceRent = 0;
			double FixedCahrges = 0;
			double LPF = 0;
			double seasonalCharges = 0;
			String str_CATEGORY_LIST="";


			p_obj_UserData.pbl_bln_addNewTable("CP_CATEGORY","select * from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "+p_recID);

			if (p_obj_UserData.pbl_bln_isNextRowAvailable("CP_CATEGORY"))
			{
				if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","FIXED_CHARGES_ADJ")!=null)
				{
					FixedCahrges = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","FIXED_CHARGES_ADJ"));

				}
				if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","METER_RENT_ADJ")!=null)
				{
					meterRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","METER_RENT_ADJ"));

				}

				if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SERVICE_RENT_ADJ")!=null)
				{
					serviceRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SERVICE_RENT_ADJ"));

				}

				if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPFPANELTY_ADJ")!=null)
				{
					LPF = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPFPANELTY_ADJ"));

				}
				if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SEASONAL_CHARGES_adj")!=null)
				{
					seasonalCharges = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SEASONAL_CHARGES_adj"));

				}
				str_CATEGORY_LIST = p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST");

			}
//			System.out.println("@@@@@@@@@@@@@@@===FixedCharges==="+FixedCahrges);
//			System.out.println("@@@@@@@@@@@@@@@===MeterRent==="+meterRent);
//			System.out.println("@@@@@@@@@@@@@@@===ServieceRent==="+serviceRent);
//			System.out.println("@@@@@@@@@@@@@@@===LPF==="+LPF);
//			System.out.println("@@@@@@@@@@@@@@@===Seasonal charges==="+seasonalCharges);
//
//			System.out.println("@@@@@@@@@@@@@@@@@@ Ending Here @@@@@@@@@@@@@@@@@@@@@@@");
//			System.out.println("..................End Abdul Qayyum.................");
//			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
			
//			int_BillCycID
			
		   
			
		   String query = "";
			

			 int total_adj_khw = 0 ;
			 total_adj_khw =    int_UnitsAdjustedOffPeak_KWH+int_UnitsAdjustedPeak_KWH ;
			 
			 
			 double dbl_TotalAdjustmentAmount_total = 0  , dbl_ED_total = 0 ,
					 dbl_ind_rebate_total = 0   , dbl_AQTA_total = 0  ,
					 dbl_AQTA2_total = 0  , dbl_AQTA3_total = 0  , dbl_AQTA4_total = 0 ,
					 dbl_AQTA5_total = 0  , dbl_AQTA7_total = 0  , dbl_ADMC_total = 0 ,
					 dbl_GST_total = 0 ,dbl_GST_Subsidy_total = 0 ,dbl_NJS_total = 0 ,
					 dbl_VariableCharges_total = 0 ,dbl_dssur_total = 0 ,dbl_uofsur_total = 0 ,
					 dbl_fcsur_total = 0 ,dbl_trsur_total = 0 ,dbl_AgrTariffSub_total = 0 ,
					 dbl_AgrFixSub_total = 0 ,dbl_AgrGSTSub_total = 0 ,
					 dbl_FixedCharges_total = 0 ,dbl_IncomeTax_total = 0  ,
							 dbl_LPF_total = 0 ,
					 dbl_EITTax_total = 0 ,dbl_FTax_total = 0 ,dbl_SalesTax_total = 0 ,
					 dbl_SeasonalCharges_total = 0 ,dbl_EQSur_total = 0 ,dbl_adv_it_total = 0 ,
					 dbl_st_retailer_total = 0 ,dbl_it_stealmelters_total = 0 ,
//					 dbl_TotalAdjustmentAmount_total_tot = 0 ,
					 dbl_TotalSubsidy_total = 0 , dbl_cmd_relief = 0 , 
					 dbl_additional_sal_tax_total = 0 ,dbl_ZRIR_VAR_total = 0 ,
					 dbl_ZRIR_FIX_total = 0 ,dbl_ZRIR_NJS_total = 0 ,
					 dbl_ZRIR_SEASIONAL_total = 0 ,dbl_ZRIR_FC_total = 0 ,
					 dbl_ZRIR_AQTA1_total = 0 ,dbl_ZRIR_AQTA2_total = 0 ,
					 dbl_ZRIR_AQTA3_total = 0 ,dbl_ZRIR_AQTA4_total = 0 ,
					 dbl_ZRIR_AQTA5_total = 0 ,dbl_ZRIR_AQTA7_total = 0 ,
					 dbl_ZRIR_ADMC_total = 0 ,dbl_ISP2_TARIFF_DIFF_total = 0  ,
					 dbl_PMREL22_DIFF_total = 0 ,dbl_ISP2_RELIEF_total = 0 ,
					 
				   	dbl_WDI25_VAR_total = 0 , dbl_WDI25_FCSUR_total = 0 , dbl_WDI25_AQTA_total =0,
					 
					 
					 dbl_ISP2_DISCOUNT_total = 0 ,dbl_ISP2_AQTA3_total = 0 ,
					 dbl_ISP2_AQTA4_total = 0 ,dbl_ISP2_AQTA5_total = 0 ,
					 dbl_ISP2_AQTA7_total = 0 ,dbl_UMPL_AQTA_total = 0 ,
					 dbl_UMPL_AQTA7_total = 0 ,
					 dbl_UMPL_VAR_total = 0 	, 
					 dbl_AgriSubPrv_total = 0 , 
					 dbl_AgriSubFed_total = 0, 
					 dbl_AgriTODRelief_total = 0;
			 
			 int int_UnitsToBeCharged_OffPeak_KWH = 0;
				int int_UnitsToBeCharged_OffPeak_KVARH = 0;
				int int_UnitsToBeCharged_OffPeak_MDI = 0;
				int int_UnitsToBeCharged_Peak_KWH = 0;
				int int_UnitsToBeCharged_Peak_KVARH = 0;
				int int_UnitsToBeCharged_Peak_MDI = 0;
				int is_cmd_relief  = 0 ;
	           
	           
				if ( int_No_of_Months ==0){
					int_No_of_Months =1;
				}
	            System.out.println("unitsAdjusted is ***************()()()()()()  "+unitsAdjusted);
	            
	            int int_adjUnits = 0 ;
				int int_noOfmonthcheck = 0 ;
				int_noOfmonthcheck = int_No_of_Months-1;
//				int int_forCheckOffP;
//                int int_forCheckP;
				
                int int_forCheckOffP = 0;
                int int_forCheckP = 0;
	            
				if (unitsAdjusted < 0 ) {
					
					int int_netUnits = 0 ;
					
	                int int_netUnits_peak = 0;
                    int int_netUnits_Offpeak = 0;
                    int int_UnitsChargedOffPeak_KWH_for_display = 0;
                    int int_UnitsChargedPeak_KWH_for_display = 0;
					
					int_adjUnits = unitsAdjusted * -1;
					 System.out.println("int_adjUnits is ***************()()()()()()  "+int_adjUnits);
					int int_detectionAdj = 0 , int_countDetection = 0;
					
					if (str_CATEGORY_LIST.equals("C") || str_CATEGORY_LIST.equals("D") || str_CATEGORY_LIST.equals("E") ){
		            	String str_detectionCheck = " SELECT NVL(SUM(AH_TOTAL_ADJUSTED_UNITS),0) , COUNT(*) \n " +
		            			                      "From TBL_ADJUSTMENT_HISTORY where AH_STATUS = 10 AND AH_CUST_ID_REF = "+p_custID+" \n " +
		            			                      " AND AH_BILLCYC_ID_REF BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+" \n" +
		            			                      " AND AH_CATEGORY = '"+str_CATEGORY_LIST+"' ";
		            	
		            	
//		            	 str_check_credit_adj = " SELECT NVL(SUM(AH_TOTAL_ADJUSTED_UNITS),0) , COUNT(*) \n " +
//		            	 		                " From TBL_ADJUSTMENT_HISTORY where AH_STATUS = 10 AND AH_CUST_ID_REF = " + p_custID + " \n " + " " +
//		            	 		                " AND AH_BILLCYC_ID_REF BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + " \n" + "" +
//		            	 		                " AND AH_CATEGORY = '" + str_CATEGORY_LIST + "' ";
                         
		            	
		            	 p_obj_UserData.prt_vid_setQuery(str_detectionCheck);
//		            	 try
//		          		  {
//		            	 int_detectionAdj   = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
//		            	 int_countDetection = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
//		          		}catch(Exception ex){}
		            	 
		            	 try {
                             int_UnitsChargedOffPeak_KWH_for_display = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
                             int_UnitsChargedPeak_KWH_for_display = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));                             
		            	 }catch(Exception ex){}
		            	 
		            	 
		            	 if (int_UnitsChargedPeak_KWH_for_display == 0) {
                             System.out.println("This Customer have no Debit Adjustment Againt " + str_CATEGORY_LIST + " Category so credit adjustment not allowed ");
                             this.str_ErrorList1 = "This Customer have no Debit Adjustment Againt " + str_CATEGORY_LIST + " Category so credit adjustment not allowed ";
                             return false;
                          }

                          if (int_UnitsChargedPeak_KWH_for_display > 0 && int_UnitsChargedOffPeak_KWH_for_display < int_adjUnits) {
                             System.out.println("you can not adjust more than " + int_UnitsChargedOffPeak_KWH_for_display + " Units against " + str_CATEGORY_LIST + "  Category . ");
                             this.str_ErrorList1 = "you can not adjust more than " + int_UnitsChargedOffPeak_KWH_for_display + " Units against " + str_CATEGORY_LIST + "  Category   ";
                             return false;
                          }
		            	 
		            	 
		            	 
		            	 
//		            	 if ( int_countDetection ==0){
//		            		 System.out.println("This Customer have no Debit Adjustment Againt "+str_CATEGORY_LIST+" Category so credit adjustment not allowed ");
//		            		 str_ErrorList1 = "This Customer have no Debit Adjustment Againt "+str_CATEGORY_LIST+" Category so credit adjustment not allowed " ;			
//		     				return false; 
//		            	 }
//		            	 if ( int_countDetection > 0 &&  int_detectionAdj < int_adjUnits ){
//		            		 System.out.println("you can not adjust more than "+int_detectionAdj+" Units against "+str_CATEGORY_LIST+"  Category . ");
//		            		 str_ErrorList1 =   "you can not adjust more than "+int_detectionAdj+" Units against "+str_CATEGORY_LIST+"  Category   " ;			
//		     				return false; 
//		            	 }
					 }
					
//					String str_check_credit_adj = "	SELECT KWH_OFFPEAK+KWH_PEAK fROM (  \n " +
//							  " 	 SELECT   \n " +
//								         " 	MH_CUST_ID_REF ,  SUM(NVL(MH_KWH_SET1,0))+SUM  (NVL(MH_KWH_SET3,0)) + SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS KWH_OFFPEAK ,  SUM(NVL(MH_KWH_SET2,0))+SUM(NVL(MH_KWH_SET4,0))+ SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS  KWH_PEAK \n " +
////       "MH_CUST_ID_REF ,  SUM(NVL(MH_KWH_SET1,0))+SUM( case when "+int_cta_id_Ref+"  =1 then abs(NVL(MH_KWH_SET3,0))   else NVL(MH_KWH_SET3,0) end ) + SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS KWH_OFFPEAK ,  SUM(NVL(MH_KWH_SET2,0))+SUM( case when "+int_cta_id_Ref+" = 1 then abs(NVL(MH_KWH_SET4,0))   else NVL(MH_KWH_SET4,0) end )+ SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS  KWH_PEAK \n " +
//								"  FROM TBL_MRHISTORY   \n " +
//								" inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n " +  
//								"  LEFT OUTER JOIN (  \n " +
//												"  select  ah_cust_id_ref  , \n " + 
//												"  SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS , \n " + 
//												"  SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS  \n " +
//												" From  tbl_ADJUSTMENT_HISTORY  \n " +
//												"  WHERE AH_STATUS IN (10) AND ah_cust_id_ref = "+p_custID+" AND ah_billcyc_id_ref BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+"   \n " +
//												"  GROUP BY ah_cust_id_ref   )  \n " +
//								"  ON MH_CUST_ID_REF = ah_cust_id_ref  \n " +						                                 
//								"  WHERE MH_CUST_ID_REF = "+p_custID+" AND  MH_BILLCYC_ID_REF BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+"   GROUP BY MH_CUST_ID_REF)  ";
					
					String str_check_credit_adj = 	" SELECT sum(KWH_OFFPEAK+KWH_PEAK) fROM (\n " +  
					" 	 SELECT \n " +  
					      "  MH_CUST_ID_REF , MH_BILLCYC_ID_REF,  SUM(NVL(MH_KWH_SET1,0))+SUM  (NVL(MH_KWH_SET3,0)) + SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS KWH_OFFPEAK ,  SUM(NVL(MH_KWH_SET2,0))+SUM(NVL(MH_KWH_SET4,0))+ SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS  KWH_PEAK \n " +  
					"  FROM TBL_MRHISTORY \n " +  
					"  inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF \n " +  
					"  LEFT OUTER JOIN ( \n " +  
					"  select  ah_cust_id_ref  ,ah_billcyc_id_ref , \n " +  
					"  SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS ,\n " +  
					"  SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS \n " +  
					"  From  tbl_ADJUSTMENT_HISTORY \n " +   
					"  WHERE AH_STATUS IN (10) AND ah_cust_id_ref = "+p_custID+" AND ah_billcyc_id_ref BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+"  \n " +  
					"  GROUP BY ah_cust_id_ref , ah_billcyc_id_ref   ) \n " +  
					"  ON MH_CUST_ID_REF = ah_cust_id_ref and ah_billcyc_id_ref = MH_BILLCYC_ID_REF \n " +  
					"   WHERE MH_CUST_ID_REF = "+p_custID+"  AND  MH_BILLCYC_ID_REF BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+"    GROUP BY MH_CUST_ID_REF,MH_BILLCYC_ID_REF) ";
					
					str_check_credit_adj = " SELECT  sum(case when TRF_NOOFTIMESLICES = 1 then  KWH_OFFPEAK+KWH_PEAK else KWH_OFFPEAK  end  ) KWH_OFFPEAK ," +
							                       " sum( case when TRF_NOOFTIMESLICES = 1 then 0 else KWH_PEAK  end ) KWH_PEAK  " +
							                       " fROM (\n  SELECT   MH_CUST_ID_REF , MH_BILLCYC_ID_REF,  " +
							                                  " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_KWH_SET2+case when " + int_cta_id_Ref + "  =1 then abs(NVL(MH_KWH_SET3,0))   else NVL(MH_KWH_SET3,0) end + NVL(AH_OP_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET1+case when " + int_cta_id_Ref + "  =1 then abs(NVL(MH_KWH_SET3,0))   else NVL(MH_KWH_SET3,0) end + NVL(AH_OP_ADJUSTED_UNITS,0)) END ) , 0)  AS KWH_OFFPEAK ," +
							                            " " + " NVL(SUM(   CASE WHEN TRF_CODE IN ( 47,53) THEN   (MH_KWH_SET1+ NVL(AH_P_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET2+case when " + int_cta_id_Ref + "  =1 then abs(NVL(MH_KWH_SET4,0))   else NVL(MH_KWH_SET4,0) end+ NVL(AH_P_ADJUSTED_UNITS,0)) END    ) , 0)  AS  KWH_PEAK  ,\n " 
							                                  + " max(TRF_NOOFTIMESLICES) TRF_NOOFTIMESLICES " + "" +
							                            		" FROM TBL_MRHISTORY \n " + "  " +
							                            		 "inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF \n " + "  " +
							                            		" LEFT OUTER JOIN ( \n " + "  select  ah_cust_id_ref  ,ah_billcyc_id_ref , \n " + " " +
							                            				          " SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS ,\n " + " " +
							                            				          " SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS \n " + "  " +
							                            				         " From  tbl_ADJUSTMENT_HISTORY \n " + "  " +
							                            				         " WHERE AH_STATUS IN (10) AND ah_cust_id_ref = " + p_custID + " " +
							                            				         " AND ah_billcyc_id_ref BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  " +
							                            				         " AND " + int_BillCycID + "  \n " + "  GROUP BY ah_cust_id_ref , ah_billcyc_id_ref   ) \n " + " " +
							                            	 "  ON MH_CUST_ID_REF = ah_cust_id_ref and ah_billcyc_id_ref = MH_BILLCYC_ID_REF \n " + " " +
							                       "  WHERE MH_CUST_ID_REF = " + p_custID + "  AND  MH_BILLCYC_ID_REF BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + "   " +
							                  " GROUP BY MH_CUST_ID_REF,MH_BILLCYC_ID_REF) ";
                    
               
					
					
					
					
					 p_obj_UserData.prt_vid_setQuery(str_check_credit_adj);
//	            	 try
//	          		  {
//	            		 int_netUnits =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
//	          		}catch(Exception ex){}
	            	 
	            	 try {
                         int_netUnits_Offpeak = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
                         int_netUnits_peak = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
	            	 }catch(Exception ex){}
	            	 
	            	 
//	            	 int_forCheckOffP = 0;
//                     int_forCheckP = 0;
                     if (int_total_adj_kwh_peak < 0) {
                        int_forCheckP = int_total_adj_kwh_peak * -1;
                     }

                     if (int_total_adj_kwh_Offpeak < 0) {
                        int_forCheckOffP = int_total_adj_kwh_Offpeak * -1;
                     }

                     String units;
                     if (int_netUnits_Offpeak < 0 && int_total_adj_kwh_Offpeak != 0) {
                        units = "";
                        if (int_noOfmonthcheck > 1) {
                           units = "Units";
                        } else {
                           units = "Unit";
                        }

                        System.out.println("Your Net OffPeak " + units + " are " + int_netUnits_Offpeak + " so adjustment OffPeak not possible  ");
                        this.str_ErrorList1 = "Your Net OffPeak " + units + " are " + int_netUnits_Offpeak + " so adjustment OffPeak not possible    ";
                        return false;
                     }

                     if (int_netUnits_peak < 0 && int_total_adj_kwh_peak != 0) {
                        units = "";
                        if (int_noOfmonthcheck > 1) {
                           units = "Units";
                        } else {
                           units = "Unit";
                        }

                        System.out.println("Your Net Peak " + units + " are " + int_netUnits_peak + " so adjustment for Peak not possible  ");
                        this.str_ErrorList1 = "Your Net Peak " + units + " are " + int_netUnits_peak + " so adjustment for Peak not possible    ";
                        return false;
                     }

                     if (int_total_adj_kwh_peak != 0 && int_forCheckP > int_netUnits_peak) {
                        System.out.println("  Adjuste Peak units not be greater than " + int_netUnits_peak + " Units   ");
                        this.str_ErrorList1 = " Adjuste Peak units not be greater than " + int_netUnits_peak + " Units   ";
                        return false;
                     }

                     if (int_total_adj_kwh_Offpeak != 0 && int_forCheckOffP > int_netUnits_Offpeak) {
                        System.out.println("  Adjuste OffPeak units not be greater than " + int_netUnits_Offpeak + " Units   ");
                        this.str_ErrorList1 = "  Adjuste OffPeak units not be greater than " + int_netUnits_Offpeak + " Units   ";
                        return false;
                     }
                  
	            	 
	            	 
//	            	 if ( int_netUnits <0){
//	            		 String units = "";
//	            		 if (int_noOfmonthcheck >1)
//	            		 { units = "Units";}
//	            		 else { units = "Unit";}
//	            		 
//	            		 System.out.println("Your Net "+units+" are "+int_netUnits+" so adjustment not possible  ");
//	            		 str_ErrorList1 = "Your Net "+units+" are "+int_netUnits+" so adjustment not possible    " ;			
//	     				return false;
//	            	 }
//	            	 
//	            	 
////	          if ( int_adjUnits > int_netUnits && int_cta_id_Ref !=1) { to be change . testing in progress
//	            	 if ( int_adjUnits > int_netUnits ) {
//	            		 System.out.println(" Adjusted units not be greater than "+int_netUnits+" Units   ");
//	            		 str_ErrorList1 = " Adjusted units not be greater than "+int_netUnits +" Units   " ;			
//	     				return false;
//	            	 }
				
				}

				
//				--  old work
////			   int char_remOffPeak_kwh = int_UnitsChargedOffPeak_KWH%int_No_of_Months ;
//			   int adj_remOffPeak_kwh = int_UnitsAdjustedOffPeak_KWH%int_No_of_Months ;
//				
////				int_UnitsChargedOffPeak_KWH = Math.round(int_UnitsChargedOffPeak_KWH/int_No_of_Months) ;
//				int_UnitsAdjustedOffPeak_KWH = Math.round(int_UnitsAdjustedOffPeak_KWH/int_No_of_Months) ;
//				
////				int int_UnitsChargedOffPeak_KWH_ = int_UnitsChargedOffPeak_KWH+char_remOffPeak_kwh;
//				int int_UnitsAdjustedOffPeak_KWH_ = int_UnitsAdjustedOffPeak_KWH+adj_remOffPeak_kwh ;
//			
//				
////				    int char_remOffPeak_kvrh = int_UnitsChargedOffPeak_KVARH%int_No_of_Months ;
//				   int adj_remOffPeak_kvrh = int_UnitsAdjustedOffPeak_KVARH%int_No_of_Months ;
//				
////				int_UnitsChargedOffPeak_KVARH = Math.round(int_UnitsChargedOffPeak_KVARH/int_No_of_Months) ;
//				int_UnitsAdjustedOffPeak_KVARH = Math.round(int_UnitsAdjustedOffPeak_KVARH/int_No_of_Months) ;
//				
////				int int_UnitsChargedOffPeak_KVARH_ =  int_UnitsChargedOffPeak_KVARH+char_remOffPeak_kvrh;
//				int int_UnitsAdjustedOffPeak_KVARH_ = int_UnitsAdjustedOffPeak_KVARH+adj_remOffPeak_kvrh;
//				
////				int_UnitsChargedOffPeak_MDI = Math.round(int_UnitsChargedOffPeak_MDI/int_No_of_Months) ;
//				int_UnitsAdjustedOffPeak_MDI = Math.round(int_UnitsAdjustedOffPeak_MDI/int_No_of_Months) ;
//				
////				    int char_remPeak_kwh = int_UnitsChargedPeak_KWH%int_No_of_Months ;
//				   int adj_remPeak_kwh = int_UnitsAdjustedPeak_KWH%int_No_of_Months ;
//				
////				int_UnitsChargedPeak_KWH = Math.round(int_UnitsChargedPeak_KWH/int_No_of_Months) ;
//				int_UnitsAdjustedPeak_KWH = Math.round(int_UnitsAdjustedPeak_KWH/int_No_of_Months) ;
//				
////				int int_UnitsChargedPeak_KWH_ = int_UnitsChargedPeak_KWH+char_remPeak_kwh;
//				int int_UnitsAdjustedPeak_KWH_ = int_UnitsAdjustedPeak_KWH+adj_remPeak_kwh;
//				
////				    int char_remPeak_kvrh = int_UnitsChargedPeak_KVARH%int_No_of_Months ;
//				   int adj_remPeak_kvrh = int_UnitsAdjustedPeak_KVARH%int_No_of_Months ;
//				
////				int_UnitsChargedPeak_KVARH = Math.round(int_UnitsChargedPeak_KVARH/int_No_of_Months) ;
//				int_UnitsAdjustedPeak_KVARH = Math.round(int_UnitsAdjustedPeak_KVARH/int_No_of_Months) ;
//
////				int int_UnitsChargedPeak_KVARH_ = int_UnitsChargedPeak_KVARH+char_remPeak_kvrh;
//				int int_UnitsAdjustedPeak_KVARH_ = int_UnitsAdjustedPeak_KVARH+adj_remPeak_kvrh;
////				int_UnitsChargedPeak_MDI = Math.round(int_UnitsChargedPeak_MDI/int_No_of_Months) ;
//				int_UnitsAdjustedPeak_MDI = Math.round(int_UnitsAdjustedPeak_MDI/int_No_of_Months) ;
				
				
				
//				int_UnitsToBeCharged_OffPeak_KWH = Math.round(int_UnitsToBeCharged_OffPeak_KWH/int_No_of_Months) ;
//				int_UnitsToBeCharged_OffPeak_KVARH = Math.round(int_UnitsToBeCharged_OffPeak_KVARH/int_No_of_Months) ;
//				int_UnitsToBeCharged_OffPeak_MDI = Math.round(int_UnitsToBeCharged_OffPeak_MDI/int_No_of_Months) ;
//				int_UnitsToBeCharged_Peak_KWH = Math.round(int_UnitsToBeCharged_Peak_KWH/int_No_of_Months) ;
//				int_UnitsToBeCharged_Peak_KVARH = Math.round(int_UnitsToBeCharged_Peak_KVARH/int_No_of_Months) ;
//				int_UnitsToBeCharged_Peak_MDI = Math.round(int_UnitsToBeCharged_Peak_MDI/int_No_of_Months) ;
				
				
				
//				int_UnitsAdjustedOffPeak_KWH   =  (int) (int_UnitsAdjustedOffPeak_KWH_rslt   - (Math.floor(int_UnitsAdjustedOffPeak_KWH_rslt/(int_No_of_Months)) * (int_No_of_Months-1)));
				String str_delete = "delete from ADJUSTMENT_HISTORY where AH_record_id = "+p_recID ;
				p_obj_UserData.pbl_stc_rst_executeQueryCommitted(str_delete); // committed at once like Compiere (FNC_GET_FPA is autonomous)
				
//				int int_BillCycID_fpa = int_BillCycID ;
				String str_select_charged = "";
				
			int 	int_UnitsChargedOffPeak_KWH_for_display = 0 ;
			int 	int_UnitsChargedPeak_KWH_for_display = 0 ;
			 	
			int 	int_UnitsChargedOffPeak_KVARH_for_display = 0 ;
			int 	int_UnitsChargedPeak_KVARH_for_display = 0 ;
			int 	int_UnitsChargedOffPeak_MDI_for_display = 0 ;
			int 	int_UnitsChargedPeak_MDI_for_display = 0 ;
			
			
			
			double  douFPA_ETAX_NET = 0 ;
			double  douFPA_GST_NET = 0 ;
			double  douFPA_VC_NET = 0 ;
			double  douFPA_ED_NET = 0 ;
			double  douFPA_FTAX_NET = 0 ;
			double  douFPA_RSTAX_NET =0 ;
			double  douFPA_IT_NET = 0 ;
			double  douFPA_AITAX_NET = 0 ;
			double  total_adjFPA_NET = 0;
			
			String str_check_netUnits =  "";
			// old 
// 		 str_check_netUnits =  	 "  SELECT   \n " + 
//				"  NVL(SUM( MH_KWH_SET1+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) , 0) AS KWH_OFFPEAK_TOTAL ,  \n " +
//				"  NVL(SUM(MH_KWH_SET2+MH_KWH_SET4+ NVL(AH_P_ADJUSTED_UNITS,0)) , 0) AS  KWH_PEAK_TOTAL  ,  \n " +
//				"  NVL(SUM(MH_KVARH_SET1+MH_KVARH_SET3 ) , 0) AS  KVARH_OFFPEAK_TOTAL, \n " +
//				"  NVL(SUM(MH_KVARH_SET2+MH_KVARH_SET4), 0) AS KVARH_PEAK_TOTAL ,   \n " +                        
//				"  NVL(SUM(MH_MDI_SET1+MH_MDI_SET3) , 0)  AS MDI_OFFPEAK_TOTAL ,  \n " +
//				"  NVL(SUM(MH_MDI_SET2+MH_MDI_SET4) , 0) AS MDI_PEAK_TOTAL   \n " +
//				"  FROM TBL_MRHISTORY  \n " +
//				"   inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n " +  
//				"  LEFT OUTER JOIN (  \n " +
//				                 "  select  ah_cust_id_ref , ah_billcyc_id_ref ,  \n " + 
//				                           "  SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS ,  \n " + 
//										"   SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS  \n " +
//										"  From  tbl_ADJUSTMENT_HISTORY  \n " +
//										"  WHERE AH_STATUS IN (10) AND ah_cust_id_ref =  "+p_custID+"  AND ah_billcyc_id_ref BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+" \n " +
//										"  GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )  \n " +
//				"  ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref  \n " +
//				"  WHERE MH_CUST_ID_REF = "+p_custID+" AND  MH_BILLCYC_ID_REF BETWEEN "+int_BillCycID+"-"+int_noOfmonthcheck+"  AND "+int_BillCycID+"   " ;
//		
//		change
		 str_check_netUnits = " SELECT " +
		 		   " CASE WHEN TRF_NOOFTIMESLICES = 1 THEN KWH_OFFPEAK_TOTAL+KWH_PEAK_TOTAL ELSE KWH_OFFPEAK_TOTAL END  KWH_OFFPEAK_TOTAL ," +
		 		   " CASE WHEN  TRF_NOOFTIMESLICES = 1 THEN 0 ELSE KWH_PEAK_TOTAL END AS KWH_PEAK_TOTAL , " +
		 		   " KVARH_OFFPEAK_TOTAL , KVARH_PEAK_TOTAL , MDI_OFFPEAK_TOTAL ,  MDI_PEAK_TOTAL  ,total_count   " +
		 		                 " FROM (  SELECT\n   NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_KWH_SET2+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET1+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) END ) , 0) AS KWH_OFFPEAK_TOTAL , \n  " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN   (MH_KWH_SET1+ NVL(AH_P_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET2+MH_KWH_SET4+ NVL(AH_P_ADJUSTED_UNITS,0)) END    ) , 0) AS  KWH_PEAK_TOTAL  , \n " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN   (MH_KVARH_SET2+MH_KVARH_SET3) ELSE (MH_KVARH_SET1+MH_KVARH_SET3) END    ) , 0) AS  KVARH_OFFPEAK_TOTAL, \n  " +
								 		            " NVL(SUM(   CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_KVARH_SET1) ELSE (MH_KVARH_SET2+MH_KVARH_SET4) END  ), 0) AS KVARH_PEAK_TOTAL , \n  " +
								 		            " NVL(SUM(   CASE WHEN TRF_CODE IN ( 47,53) THEN (MH_MDI_SET2+MH_MDI_SET3) ELSE (MH_MDI_SET1+MH_MDI_SET3) END   ) , 0)  AS MDI_OFFPEAK_TOTAL , \n  " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_MDI_SET1) ELSE MH_MDI_SET2+MH_MDI_SET4  END   ) , 0) AS MDI_PEAK_TOTAL, \n " +
								 		            " max(TRF_NOOFTIMESLICES) TRF_NOOFTIMESLICES , count(*) as total_count   " +
								 		    " FROM TBL_MRHISTORY  \n    " +
								 		    "inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n   " +
								 		    "LEFT OUTER JOIN (  \n   select  ah_cust_id_ref , ah_billcyc_id_ref ,  \n  " +
								 		                      " SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS ,  \n   " +
								 		                      " SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS  \n   " +
								 		                      " From  tbl_ADJUSTMENT_HISTORY  \n   " +
								 		                    "WHERE AH_STATUS IN (10) AND ah_cust_id_ref = " + p_custID + "  " +
								 		                    		"AND ah_billcyc_id_ref BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + " \n " + "  " +
								 		                    " GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )  \n " + "  ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref  \n " + " " +
						" WHERE MH_CUST_ID_REF = " + p_custID + " AND  MH_BILLCYC_ID_REF BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + " )  ";
		 
		 str_check_netUnits = " SELECT " +
		 		   " CASE WHEN TRF_NOOFTIMESLICES = 1 THEN KWH_OFFPEAK_TOTAL+KWH_PEAK_TOTAL ELSE KWH_OFFPEAK_TOTAL END  KWH_OFFPEAK_TOTAL ," +
		 		   " CASE WHEN  TRF_NOOFTIMESLICES = 1 THEN 0 ELSE KWH_PEAK_TOTAL END AS KWH_PEAK_TOTAL , " +
		 		   " KVARH_OFFPEAK_TOTAL , KVARH_PEAK_TOTAL , MDI_OFFPEAK_TOTAL ,  MDI_PEAK_TOTAL  ,total_count   " +
		 		                 " FROM (  SELECT\n   NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_KWH_SET2+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET1 + NVL(AH_OP_ADJUSTED_UNITS,0)) END ) , 0) AS KWH_OFFPEAK_TOTAL , \n  " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN   (MH_KWH_SET1+ NVL(AH_P_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET2+ NVL(AH_P_ADJUSTED_UNITS,0)) END    ) , 0) AS  KWH_PEAK_TOTAL  , \n " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN   (MH_KVARH_SET2+MH_KVARH_SET3) ELSE (MH_KVARH_SET1) END    ) , 0) AS  KVARH_OFFPEAK_TOTAL, \n  " +
								 		            " NVL(SUM(   CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_KVARH_SET1) ELSE (MH_KVARH_SET2) END  ), 0) AS KVARH_PEAK_TOTAL , \n  " +
								 		            " NVL(SUM(   CASE WHEN TRF_CODE IN ( 47,53) THEN (MH_MDI_SET2+MH_MDI_SET3) ELSE (MH_MDI_SET1) END   ) , 0)  AS MDI_OFFPEAK_TOTAL , \n  " +
								 		            " NVL(SUM(  CASE WHEN TRF_CODE IN ( 47,53) THEN  (MH_MDI_SET1) ELSE MH_MDI_SET2  END   ) , 0) AS MDI_PEAK_TOTAL, \n " +
								 		            " max(TRF_NOOFTIMESLICES) TRF_NOOFTIMESLICES , count(*) as total_count   " +
								 		    " FROM TBL_MRHISTORY  \n    " +
								 		    "inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n   " +
								 		    "LEFT OUTER JOIN (  \n   select  ah_cust_id_ref , ah_billcyc_id_ref ,  \n  " +
								 		                      " SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS ,  \n   " +
								 		                      " SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS  \n   " +
								 		                      " From  tbl_ADJUSTMENT_HISTORY  \n   " +
								 		                    "WHERE AH_STATUS IN (10) AND ah_cust_id_ref = " + p_custID + "  " +
								 		                    		"AND ah_billcyc_id_ref BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + " \n " + "  " +
								 		                    " GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )  \n " + "  ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref  \n " + " " +
						" WHERE MH_CUST_ID_REF = " + p_custID + " AND  MH_BILLCYC_ID_REF BETWEEN " + int_BillCycID + "-" + int_noOfmonthcheck + "  AND " + int_BillCycID + " )  ";
        
			
		  int int_total_kwh_net_offpeak = 0; 
		  int int_total_kwh_net_peak = 0;
		  int int_total_kvarh_net_offpeak = 0; 
		  int int_total_kvarh_net_peak = 0;
		  
		  int int_total_mdi_net_offpeak = 0; 
		  int int_total_mdi_net_peak = 0;
		  int int_historycount = 0 ;
		  
		  
		 	 p_obj_UserData.prt_vid_setQuery(str_check_netUnits);
        	 try
      		  {
        		 int_total_kwh_net_offpeak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
        		 int_total_kwh_net_peak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
        		 int_total_kvarh_net_offpeak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(3));
        		 int_total_kvarh_net_peak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(4));
        		 int_total_mdi_net_offpeak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(5));
        		 int_total_mdi_net_peak =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(6));
        		 int_historycount =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(7));
        		 
      		}catch(Exception ex){}
        	 p_obj_UserData.prt_vid_setQuery(" select count(*) From tbl_allow_adj_more24Months where cid =  "+p_custID+" ");
         	int int_ount = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));       	
         	if ( int_ount == 0){
        	 if (int_historycount < int_noOfmonthcheck){
        		 System.out.println(" No of months not be greater than "+int_historycount+" for this customer  ");
                 this.str_ErrorList1 = "  No of months not be greater than "+int_historycount+" for this customer.\n" +
                 		"For reference first  check number of billed months of this customer ";
                 return false;
        	 }
         	}
        	 
        	     System.out.println("int_total_kwh_net_offpeak --1  ****   _______ " +int_total_kwh_net_offpeak);
				 System.out.println("int_total_kwh_net_peak --1  ****    " +int_total_kwh_net_peak);
				 System.out.println("int_total_kvarh_net_offpeak --1 ****   " +int_total_kvarh_net_offpeak);
				
				System.out.println("int_total_kvarh_net_peak --1  ****    " +int_total_kvarh_net_peak);
				 System.out.println("int_total_mdi_net_offpeak --1  ****    " +int_total_mdi_net_offpeak);
				System.out.println("int_total_mdi_net_peak --1  ****    " +int_total_mdi_net_peak);
				int int_total_calculated_kwh_offpead = 0 ,int_total_calculated_kwh_pead =0;
				int int_total_calculated_kvarh_offpead = 0 ,int_total_calculated_kvarh_pead =0;
				int int_total_calculated_mdi_offpead = 0 ,int_total_calculated_mdi_pead =0;
				int int_total_offPeak  = 0 , int_total_Peak = 0  , int_RemOffpeak = 0  , int_rempeak = 0;
				
				int_total_offPeak = int_UnitsAdjustedOffPeak_KWH ;
				int_total_Peak =  int_UnitsAdjustedPeak_KWH ;
				
				
				
	 for ( int i = 0; i < int_No_of_Months ; i++) {
		     if ( i>0)
             int_BillCycID = int_BillCycID-1;
            
             System.out.println("int_BillCycID ---- "+i+" " +int_BillCycID);

            int int_total_kwh_net = 0 , int_trf_code = 0 ;
//    old 
//            	 str_select_charged = 		  " SELECT  \n"+
//            			 " distinct MH_KWH_SET1+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0) AS KWH_OFFPEAK ,  MH_KWH_SET2+MH_KWH_SET4+ NVL(AH_P_ADJUSTED_UNITS,0) AS  KWH_PEAK  , \n"+
//            			 " MH_KVARH_SET1+MH_KVARH_SET3 AS  KVARH_OFFPEAK, MH_KVARH_SET2+MH_KVARH_SET4 AS KVARH_PEAK ,  \n"+
//            			 " MH_MDI_SET1+MH_MDI_SET3  AS MDI_OFFPEAK , MH_MDI_SET2+MH_MDI_SET4 AS MDI_PEAK  , trf_code   \n"+
//            			 " FROM TBL_MRHISTORY" +
//            			 "  inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n"+
//            			         " LEFT OUTER JOIN ( \n " +
//            			                          "select  ah_cust_id_ref , ah_billcyc_id_ref , \n" +
//            			                                 " SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS , \n " +
//            			                                 " SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS \n " +
//            			                          "From  tbl_ADJUSTMENT_HISTORY \n" +
//            			                          " WHERE AH_STATUS IN (10) AND ah_cust_id_ref = "+p_custID+"  AND ah_billcyc_id_ref = "+int_BillCycID+" \n " +
//            			                          "GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )\n"+ 
//            			         " ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref \n"+
//            			 " WHERE MH_CUST_ID_REF =  "+p_custID+" AND    MH_BILLCYC_ID_REF ="+int_BillCycID+"  \n"  ;  
            	 
//            	  new 
            	 str_select_charged = " SELECT CASE WHEN  TRF_NOOFTIMESLICES = 1 THEN KWH_OFFPEAK+KWH_PEAK ELSE KWH_OFFPEAK END AS  KWH_OFFPEAK ,  " +
            	 		                     " CASE WHEN TRF_NOOFTIMESLICES = 1  THEN 0 ELSE  KWH_PEAK END AS KWH_PEAK ," +
            	 		                     " KVARH_OFFPEAK , KVARH_PEAK , MDI_OFFPEAK , MDI_PEAK ,  trf_code   " +
            	 		                     " FROM ( SELECT  \n DISTINCT CASE WHEN  trf_code IN ( 47,53) THEN ( MH_KWH_SET2+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET1+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) END KWH_OFFPEAK , \n" +
            	 		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN ( MH_KWH_SET1+ NVL(AH_P_ADJUSTED_UNITS,0)) ELSE  ( MH_KWH_SET2+MH_KWH_SET4+ NVL(AH_P_ADJUSTED_UNITS,0)) END AS  KWH_PEAK  ,  \n " +
            	 		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN (MH_KVARH_SET2+MH_KVARH_SET3) ELSE (MH_KVARH_SET1+MH_KVARH_SET3) END AS  KVARH_OFFPEAK, \n " +
            	 		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN  MH_KVARH_SET1 ELSE (MH_KVARH_SET2+MH_KVARH_SET4) END AS KVARH_PEAK , \n " +
            	 		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN (MH_MDI_SET2+MH_MDI_SET3) ELSE (MH_MDI_SET1+MH_MDI_SET3) END  AS MDI_OFFPEAK , \n " +
            	 		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN MH_MDI_SET1 ELSE (MH_MDI_SET2+MH_MDI_SET4) END AS MDI_PEAK  , \n " +
            	 		                                                 "trf_code , \n  TRF_NOOFTIMESLICES  " +
            	 		                                                 "FROM TBL_MRHISTORY  " +
            	 		                                                 "inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n " +
            	 		                                                 "LEFT OUTER JOIN ( \n select  ah_cust_id_ref , ah_billcyc_id_ref , \n SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS , \n" +
            	 		                                                                    "  SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS \n " +
            	 		                                                                    "  From  tbl_ADJUSTMENT_HISTORY \n " +
            	 		                                                                    "  WHERE AH_STATUS IN (10) AND ah_cust_id_ref = " + p_custID + "  AND ah_billcyc_id_ref = " + int_BillCycID + " \n " + " " +
            	 		                                                                    " GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )\n" + " " +
            	 		                                                 " ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref \n" + "" +
            	 		                                                 " WHERE MH_CUST_ID_REF =  " + p_custID + " AND    MH_BILLCYC_ID_REF =" + int_BillCycID + " ) \n";
            	
            	 str_select_charged = " SELECT CASE WHEN  TRF_NOOFTIMESLICES = 1 THEN KWH_OFFPEAK+KWH_PEAK ELSE KWH_OFFPEAK END AS  KWH_OFFPEAK ,  " +
		                     " CASE WHEN TRF_NOOFTIMESLICES = 1  THEN 0 ELSE  KWH_PEAK END AS KWH_PEAK ," +
		                     " KVARH_OFFPEAK , KVARH_PEAK , MDI_OFFPEAK , MDI_PEAK ,  trf_code   " +
		                     " FROM ( SELECT  \n DISTINCT CASE WHEN  trf_code IN ( 47,53) THEN ( MH_KWH_SET2+MH_KWH_SET3 + NVL(AH_OP_ADJUSTED_UNITS,0)) ELSE (MH_KWH_SET1 + NVL(AH_OP_ADJUSTED_UNITS,0)) END KWH_OFFPEAK , \n" +
		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN ( MH_KWH_SET1+ NVL(AH_P_ADJUSTED_UNITS,0)) ELSE  ( MH_KWH_SET2+ NVL(AH_P_ADJUSTED_UNITS,0)) END AS  KWH_PEAK  ,  \n " +
		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN (MH_KVARH_SET2+MH_KVARH_SET3) ELSE (MH_KVARH_SET1) END AS  KVARH_OFFPEAK, \n " +
		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN  MH_KVARH_SET1 ELSE (MH_KVARH_SET2) END AS KVARH_PEAK , \n " +
		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN (MH_MDI_SET2+MH_MDI_SET3) ELSE (MH_MDI_SET1) END  AS MDI_OFFPEAK , \n " +
		                                                 " CASE WHEN  trf_code IN ( 47,53) THEN MH_MDI_SET1 ELSE (MH_MDI_SET2) END AS MDI_PEAK  , \n " +
		                                                 "trf_code , \n  TRF_NOOFTIMESLICES  " +
		                                                 "FROM TBL_MRHISTORY  " +
		                                                 "inner join tbl_md_tariffs on trf_id = MH_TRF_ID_REF  \n " +
		                                                 "LEFT OUTER JOIN ( \n select  ah_cust_id_ref , ah_billcyc_id_ref , \n SUM(NVL(AH_OP_ADJUSTED_UNITS,0)) AS AH_OP_ADJUSTED_UNITS , \n" +
		                                                                    "  SUM(NVL(AH_P_ADJUSTED_UNITS,0)) AS AH_P_ADJUSTED_UNITS \n " +
		                                                                    "  From  tbl_ADJUSTMENT_HISTORY \n " +
		                                                                    "  WHERE AH_STATUS IN (10) AND ah_cust_id_ref = " + p_custID + "  AND ah_billcyc_id_ref = " + int_BillCycID + " \n " + " " +
		                                                                    " GROUP BY ah_cust_id_ref , ah_billcyc_id_ref  )\n" + " " +
		                                                 " ON MH_CUST_ID_REF = ah_cust_id_ref AND MH_BILLCYC_ID_REF = ah_billcyc_id_ref \n" + "" +
		                                                 " WHERE MH_CUST_ID_REF =  " + p_custID + " AND    MH_BILLCYC_ID_REF =" + int_BillCycID + " ) \n";
                 p_obj_UserData.prt_vid_setQuery(str_select_charged);

            	 
            	 
            	 
            	 
            	 p_obj_UserData.prt_vid_setQuery(str_select_charged);
            	 try
          		  {
//            		 int_UnitsChargedOffPeak_KWH =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
//            		 int_UnitsChargedOffPeak_KWH_for_display = int_UnitsChargedOffPeak_KWH_for_display+ int_UnitsChargedOffPeak_KWH ;          		 
//            		 int_UnitsChargedPeak_KWH  =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
//            		 int_UnitsChargedPeak_KWH_for_display = int_UnitsChargedPeak_KWH_for_display+ int_UnitsChargedPeak_KWH ;            		 
//            		 int_UnitsChargedOffPeak_KVARH = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(3));
//            		 int_UnitsChargedOffPeak_KVARH_for_display = int_UnitsChargedOffPeak_KVARH_for_display+int_UnitsChargedOffPeak_KVARH ;             		           		            		 
//            		 int_UnitsChargedPeak_KVARH =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(4));
            		 
//            		 int_UnitsChargedPeak_KVARH_for_display = int_UnitsChargedPeak_KVARH_for_display+int_UnitsChargedPeak_KVARH;            		 
//            		 int_UnitsChargedOffPeak_MDI = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(5));
//            		 int_UnitsChargedOffPeak_MDI_for_display = int_UnitsChargedOffPeak_MDI_for_display+ int_UnitsChargedOffPeak_MDI ;            		 
//            		 int_UnitsChargedPeak_MDI = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(6));
//            		 int_UnitsChargedPeak_MDI_for_display = int_UnitsChargedPeak_MDI_for_display+ int_UnitsChargedPeak_MDI ;            		 
//            		 int_trf_code  = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(7));
            		 
            		 
            		 int_UnitsChargedOffPeak_KWH = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
                     int_UnitsChargedOffPeak_KWH_for_display += int_UnitsChargedOffPeak_KWH;
                     int_UnitsChargedPeak_KWH = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
                     int_UnitsChargedPeak_KWH_for_display += int_UnitsChargedPeak_KWH;
                     int_UnitsChargedOffPeak_KVARH = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(3));
                     int_UnitsChargedOffPeak_KVARH_for_display += int_UnitsChargedOffPeak_KVARH;
                     int_UnitsChargedPeak_KVARH = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(4));
                     int_UnitsChargedPeak_KVARH_for_display += int_UnitsChargedPeak_KVARH;
                     
                     int_forCheckOffP += int_UnitsChargedPeak_KVARH;
                     int_UnitsChargedOffPeak_MDI = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(5));
                     int_forCheckP += int_UnitsChargedOffPeak_MDI;
                     int_UnitsChargedOffPeak_MDI_for_display += int_UnitsChargedOffPeak_MDI;
                     int_UnitsChargedPeak_MDI = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(6));
                     int_UnitsChargedPeak_MDI_for_display += int_UnitsChargedPeak_MDI;
                     int_trf_code = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(7));
                             		                        		 
          		}catch(Exception ex){}
            	 
            	 int_total_kwh_net = int_UnitsChargedOffPeak_KWH+int_UnitsChargedPeak_KWH ;
            	 
            	  int   int_UnitsAdjustedOffPeak_KWH_ = 0 ;	
            	  int int_UnitsAdjustedOffPeak_KVARH_  = 0;
            	  int int_UnitsAdjustedPeak_KWH_  = 0 ;
            	  int int_UnitsAdjustedPeak_KVARH_  = 0 ;         

                int_UnitsAdjustedOffPeak_KWH = 0;
				int_UnitsAdjustedOffPeak_KVARH = 0;
				int_UnitsAdjustedOffPeak_MDI = 0;
				
				int_UnitsAdjustedPeak_KWH = 0;
				int_UnitsAdjustedPeak_KVARH = 0;
				int_UnitsAdjustedPeak_MDI = 0;

	         if (unitsAdjusted > 0 && (int_No_of_Months > 1 )  ){

//						System.out.println(" 2nd if  unitsAdjusted  is "+unitsAdjusted+"   int_No_of_Months is "+int_No_of_Months+"  int_BillCycID is "+int_BillCycID+" ") ;
						if(int_total_adj_kwh_Offpeak != 0) {
			           	 if( int_total_kwh_net_offpeak != 0  ){  
			           	   	 
//			           		 System.out.println(" 1   =  "+new Double(int_total_adj_kwh_Offpeak)+"   "+new Double(int_total_kwh_net_offpeak)+"   "+int_UnitsChargedOffPeak_KWH+"  " );
//			           		 System.out.println(" 2   =  "+(int) Math.round( ( new Double(int_total_adj_kwh_Offpeak) /  new Double(int_total_kwh_net_offpeak) )    * int_UnitsChargedOffPeak_KWH  ) );			           		 	           		
			           		int_UnitsAdjustedOffPeak_KWH =    (int) Math.round(new Double(int_total_adj_kwh_Offpeak)  *  (   1-  (  new Double(int_UnitsChargedOffPeak_KWH) / new Double(int_total_kwh_net_offpeak)  )  )/new Double(int_No_of_Months-1));
//			           		int_UnitsAdjustedOffPeak_KWH =    (int) Math.round(new Double((double)Integer.valueOf(int_total_adj_kwh_Offpeak)) * (1.0D - new Double((double)int_UnitsChargedOffPeak_KWH) / new Double((double)int_total_kwh_net_offpeak)) / new Double((double)(int_No_of_Months - 1)));
                            int_total_calculated_kwh_offpead = int_total_calculated_kwh_offpead+int_UnitsAdjustedOffPeak_KWH ;
			           		 
			           	 }  
			           	 else if ( int_total_kwh_net_offpeak == 0  ){ //  --- else case for total charge units done due to when all charged units = 0. date 2024-07-02 
			           		int_UnitsAdjustedOffPeak_KWH =  (int) Math.round(int_total_adj_kwh_Offpeak/int_No_of_Months) ;
			           		int_total_calculated_kwh_offpead = int_total_calculated_kwh_offpead+int_UnitsAdjustedOffPeak_KWH ;
			           		 
			           	 }
			           	 else int_UnitsAdjustedOffPeak_KWH = 0 ;
			            }
						
						
						if(int_total_adj_kwh_peak != 0) {
				           	 if( int_total_kwh_net_peak != 0  ){  
				           	   	 
				           		
				           		int_UnitsAdjustedPeak_KWH =    (int) Math.round(new Double(int_total_adj_kwh_peak)  *  (   1-  ( new Double(int_UnitsChargedPeak_KWH)/new Double(int_total_kwh_net_peak)   )  )/new Double(int_No_of_Months-1));
				           		int_total_calculated_kwh_pead = int_total_calculated_kwh_pead+int_UnitsAdjustedPeak_KWH ;
				           		 
				           	 }  
				           	else if ( int_total_kwh_net_peak == 0  ){ // --- else case for total charge units done due to when all charged units = 0. date 2024-07-02 
				           		int_UnitsAdjustedPeak_KWH =  (int) Math.round(int_total_adj_kwh_peak/int_No_of_Months) ;
				           		int_total_calculated_kwh_pead = int_total_calculated_kwh_pead+int_UnitsAdjustedPeak_KWH ;
				           		 
				           	 }
				           	 else int_UnitsAdjustedPeak_KWH = 0 ;
				            }
						
						if(int_total_adj_kvarh_peak != 0) {
				           	 if( int_total_kvarh_net_peak != 0  ){  
				           	   	
				           		int_UnitsAdjustedPeak_KVARH =    (int) Math.round(new Double(int_total_adj_kvarh_peak)  *  (   1-  ( new Double(int_UnitsChargedPeak_KVARH)/new Double(int_total_kvarh_net_peak)   )  )/new Double(int_No_of_Months-1));
				           		int_total_calculated_kvarh_pead = int_total_calculated_kvarh_pead+int_UnitsAdjustedPeak_KVARH ;
				           		 
				           	 }  
				           	 else if( int_total_kvarh_net_peak == 0  ){ 
				           		int_UnitsAdjustedPeak_KVARH =   (int) Math.round(int_total_adj_kvarh_peak/int_No_of_Months) ;
				           		int_total_calculated_kvarh_pead = int_total_calculated_kvarh_pead+int_UnitsAdjustedPeak_KVARH ;
				           	 }
				           	 else int_UnitsAdjustedPeak_KVARH = 0 ;
				         }
						
						if(int_total_adj_kvarh_Offpeak != 0) {
				           	 if( int_total_kvarh_net_offpeak != 0  ){  
				           	   	
				           		int_UnitsAdjustedOffPeak_KVARH =    (int) Math.round(new Double(int_total_adj_kvarh_Offpeak)  *  (   1-  (new Double(int_UnitsChargedOffPeak_KVARH) /  new Double(int_total_kvarh_net_offpeak) )  )/new Double(int_No_of_Months-1));
				           		int_total_calculated_kvarh_offpead = int_total_calculated_kvarh_offpead+int_UnitsAdjustedOffPeak_KVARH ;
				           		 
				           	 }  else if( int_total_kvarh_net_offpeak == 0  ){ 
				           		int_UnitsAdjustedOffPeak_KVARH =   (int) Math.round(int_total_adj_kvarh_Offpeak/int_No_of_Months) ;
				           		int_total_calculated_kvarh_offpead = int_total_calculated_kvarh_offpead+int_UnitsAdjustedOffPeak_KVARH ;
					           	 }
				           	 else int_UnitsAdjustedOffPeak_KVARH = 0 ;
				        }
						
						if(int_total_adj_mdi_peak != 0) {
				           	 if( int_total_mdi_net_peak != 0  ){  
				           	   	
				           		int_UnitsAdjustedPeak_MDI =    (int) Math.round(new Double(int_total_adj_mdi_peak)  *  (   1-  ( new Double(int_UnitsChargedPeak_MDI)/new Double(int_total_mdi_net_peak)   )  )/new Double(int_No_of_Months-1));
				           		int_total_calculated_mdi_pead = int_total_calculated_mdi_pead+int_UnitsAdjustedPeak_MDI ;
				           		 
				           	 }  else if( int_total_mdi_net_peak == 0  ){  
				           		int_UnitsAdjustedPeak_MDI =   (int) Math.round(int_total_adj_mdi_peak/int_No_of_Months) ;
				           		int_total_calculated_mdi_pead = int_total_calculated_mdi_pead+int_UnitsAdjustedPeak_MDI ;
				           	 }
				           	 else int_UnitsAdjustedPeak_MDI = 0 ;
				         }
						
						if(int_total_adj_mdi_Offpeak != 0) {
				           	 if( int_total_mdi_net_offpeak != 0  ){  
				           	   	
				           		int_UnitsAdjustedOffPeak_MDI =    (int) Math.round(new Double(int_total_adj_mdi_Offpeak)  *  (   1-  (new Double(int_UnitsChargedOffPeak_MDI)/ new Double(int_total_mdi_net_offpeak)   )  )/ new Double(int_No_of_Months-1));
				           		int_total_calculated_mdi_offpead = int_total_calculated_mdi_offpead+int_UnitsAdjustedOffPeak_MDI ;
				           		 
				           	 }  else if( int_total_mdi_net_offpeak == 0  ){  
				           		int_UnitsAdjustedOffPeak_MDI =   (int) Math.round(int_total_adj_mdi_Offpeak/int_No_of_Months) ;
				           		int_total_calculated_mdi_offpead = int_total_calculated_mdi_offpead+int_UnitsAdjustedOffPeak_MDI ;
					           	 }
				           	 else int_UnitsAdjustedOffPeak_MDI = 0 ;
				        }
						
						
					}	
				
	         else if  (unitsAdjusted < 0   )
              {
			  System.out.println(" first if  unitsAdjusted 88 is "+unitsAdjusted+"   int_No_of_Months is "+int_No_of_Months+"  int_BillCycID is "+int_BillCycID+" ") ;
				if(int_total_adj_kwh_Offpeak != 0) {
                	 if( int_total_kwh_net_offpeak != 0  ){  
//                	   	 
                		 System.out.println(" *******  (int) Math.round( ( new Double(int_total_adj_kwh_Offpeak) /  new Double(int_total_kwh_net_offpeak) )    * int_UnitsChargedOffPeak_KWH  ) ");
                         System.out.println(" ******* int_total_adj_kwh_Offpeak =  " + int_total_adj_kwh_Offpeak + " int_total_kwh_net_offpeak = " + int_total_kwh_net_offpeak + "  int_UnitsChargedOffPeak_KWH  = " + int_UnitsChargedOffPeak_KWH + " ");
//                		 
                		 int_UnitsAdjustedOffPeak_KWH = (int) Math.round( ( new Double(int_total_adj_kwh_Offpeak) /  new Double(int_total_kwh_net_offpeak) )    * int_UnitsChargedOffPeak_KWH  ) ;
                		 int_total_calculated_kwh_offpead = int_total_calculated_kwh_offpead+int_UnitsAdjustedOffPeak_KWH ; 
                	 }  
                	 else if ( int_total_kwh_net_offpeak == 0  ){ //  --- else case for total charge units done due to when all charged units = 0. date 2024-07-02 
 			         int_UnitsAdjustedOffPeak_KWH =  (int) Math.round(int_total_adj_kwh_Offpeak/int_No_of_Months) ;
 			         int_total_calculated_kwh_offpead = int_total_calculated_kwh_offpead+int_UnitsAdjustedOffPeak_KWH ;
 			           		 
 			         }               	                 		 
                	 else int_UnitsAdjustedOffPeak_KWH = 0 ;
                 }
                 
                 if(int_total_adj_kvarh_Offpeak != 0) {
                	 if( int_total_kvarh_net_offpeak != 0  ){              		
                		 int_UnitsAdjustedOffPeak_KVARH = (int) Math.round( ( new Double(int_total_adj_kvarh_Offpeak) /  new Double(int_total_kvarh_net_offpeak) )    * int_UnitsChargedOffPeak_KVARH  ) ;
                		 int_total_calculated_kvarh_offpead = int_total_calculated_kvarh_offpead+int_UnitsAdjustedOffPeak_KVARH ; 
                	 }  
                	 else int_UnitsAdjustedOffPeak_KVARH = 0 ;
                 }
                 
                 if(int_total_adj_mdi_Offpeak != 0) {
                	 if( int_total_mdi_net_offpeak != 0  ){
                		 
                		 
                		 int_UnitsAdjustedOffPeak_MDI = (int) Math.round( ( new Double(int_total_adj_mdi_Offpeak) /  new Double(int_total_mdi_net_offpeak) )    * int_UnitsChargedOffPeak_MDI  ) ;
                		 int_total_calculated_mdi_offpead = int_total_calculated_mdi_offpead+int_UnitsAdjustedOffPeak_MDI ; 
                	 }  
                	 else  if( int_total_mdi_net_offpeak == 0  ){
                		 int_UnitsAdjustedOffPeak_MDI	 =  (int) Math.round(int_total_adj_mdi_Offpeak/int_No_of_Months) ;
                		 int_total_calculated_mdi_offpead = int_total_calculated_mdi_offpead+int_UnitsAdjustedOffPeak_MDI ; 
                		 
                	 }
                	 else int_UnitsAdjustedOffPeak_MDI = 0 ;
                 }
  				    				 
//                 ------
                 
//    			
//    			int int_total_adj_kwh_peak = 0 ;

                 if(int_total_adj_kwh_peak != 0) {
                	 if( int_total_kwh_net_peak != 0  ){
//                		 int_UnitsAdjustedPeak_KWH = Math.round((int_UnitsAdjustedPeak_KWH / int_total_kwh_net_peak) * int_UnitsChargedPeak_KWH) ;
                		 System.out.println("  88888888888  (int) Math.round( ( new Double(int_total_adj_kwh_peak) /  new Double(int_total_kwh_net_peak) )    * int_UnitsChargedPeak_KWH  ) \n ");
                         System.out.println(" int_total_adj_kwh_peak =  " + int_total_adj_kwh_peak + " int_total_kwh_net_peak = " + int_total_kwh_net_peak + "  int_UnitsChargedPeak_KWH = " + int_UnitsChargedPeak_KWH + " ");
                		 int_UnitsAdjustedPeak_KWH = (int) Math.round( ( new Double(int_total_adj_kwh_peak) /  new Double(int_total_kwh_net_peak) )    * int_UnitsChargedPeak_KWH  ) ;
                		 int_total_calculated_kwh_pead = int_total_calculated_kwh_pead+int_UnitsAdjustedPeak_KWH ; 
                	 }  
                	 else if ( int_total_kwh_net_peak == 0  ){ // --- else case for total charge units done due to when all charged units = 0. date 2024-07-02 
			           	int_UnitsAdjustedPeak_KWH =  (int) Math.round(int_total_adj_kwh_peak/int_No_of_Months) ;
			           	int_total_calculated_kwh_pead = int_total_calculated_kwh_pead+int_UnitsAdjustedPeak_KWH ;
			           		 
			           	 }
                	 else int_UnitsAdjustedPeak_KWH = 0 ;
                 }
                 
//     			int int_total_adj_kvarh_peak = 0 ;

   				
  				  
                 if(int_total_adj_kvarh_peak != 0) {
                	 if( int_total_kvarh_net_peak != 0  ){
//                		 int_UnitsAdjustedPeak_KVARH = Math.round((int_UnitsAdjustedPeak_KVARH / int_total_kvarh_net_peak) * int_UnitsChargedPeak_KVARH) ;
                		 int_UnitsAdjustedPeak_KVARH = (int) Math.round( ( new Double(int_total_adj_kvarh_peak) /  new Double(int_total_kvarh_net_peak) )    * int_UnitsChargedPeak_KVARH  ) ;
                		 int_total_calculated_kvarh_pead = int_total_calculated_kvarh_pead+int_UnitsAdjustedPeak_KVARH ; 
                	 }  
                	 else int_UnitsAdjustedPeak_KVARH = 0 ;
                 }
                 
//      			int int_total_adj_mdi_peak = 0 ;
  				
                 if(int_total_adj_mdi_peak != 0) {
                	 if( int_total_mdi_net_peak != 0  ){
                		 
                		
//                		 int_UnitsAdjustedPeak_MDI = Math.round((int_UnitsAdjustedPeak_MDI / int_total_mdi_net_peak) * int_UnitsChargedPeak_MDI) ;
                		 int_UnitsAdjustedPeak_MDI = (int) Math.round( ( new Double(int_total_adj_mdi_peak) /  new Double(int_total_mdi_net_peak) )    * int_UnitsChargedPeak_MDI  ) ;
                		 int_total_calculated_mdi_pead = int_total_calculated_mdi_pead+int_UnitsAdjustedPeak_MDI ; 
                		
                	 }  
                	 else int_UnitsAdjustedPeak_MDI = 0 ;
                 }
	           }
			 else {
//					System.out.println(" first if  unitsAdjusted 99 is "+unitsAdjusted+"   int_No_of_Months is "+int_No_of_Months+"  int_BillCycID is "+int_BillCycID+" ") ;
				if(int_total_adj_kwh_Offpeak != 0) {
	         	 if( int_total_kwh_net_offpeak != 0  ){  
	         	   	 
//	         		 System.out.println(" 1   =   "+new Double(int_total_adj_kwh_Offpeak)+"   "+new Double(int_total_kwh_net_offpeak)+"   "+int_UnitsChargedOffPeak_KWH+"  " );
//	         		 System.out.println(" 2   =  "+(int) Math.round( ( new Double(int_total_adj_kwh_Offpeak) /  new Double(int_total_kwh_net_offpeak) )    * int_UnitsChargedOffPeak_KWH  ) );
	         		 
	         		 int_UnitsAdjustedOffPeak_KWH = (int) Math.round( ( new Double(int_total_adj_kwh_Offpeak) /  new Double(int_total_kwh_net_offpeak) )    * int_UnitsChargedOffPeak_KWH  ) ;
	         		 int_total_calculated_kwh_offpead = int_total_calculated_kwh_offpead+int_UnitsAdjustedOffPeak_KWH ; 
	         	 }  
	         	 else int_UnitsAdjustedOffPeak_KWH = 0 ;
	          }
	          
	          if(int_total_adj_kvarh_Offpeak != 0) {
	         	 if( int_total_kvarh_net_offpeak != 0  ){              		
	         		 int_UnitsAdjustedOffPeak_KVARH = (int) Math.round( ( new Double(int_total_adj_kvarh_Offpeak) /  new Double(int_total_kvarh_net_offpeak) )    * int_UnitsChargedOffPeak_KVARH  ) ;
	         		 int_total_calculated_kvarh_offpead = int_total_calculated_kvarh_offpead+int_UnitsAdjustedOffPeak_KVARH ; 
	         	 }  
	         	 else int_UnitsAdjustedOffPeak_KVARH = 0 ;
	          }
	          
	          if(int_total_adj_mdi_Offpeak != 0) {
	         	 if( int_total_mdi_net_offpeak != 0  ){
	         		 
	         		 
	         		 int_UnitsAdjustedOffPeak_MDI = (int) Math.round( ( new Double(int_total_adj_mdi_Offpeak) /  new Double(int_total_mdi_net_offpeak) )    * int_UnitsChargedOffPeak_MDI  ) ;
	         		 int_total_calculated_mdi_offpead = int_total_calculated_mdi_offpead+int_UnitsAdjustedOffPeak_MDI ; 
	         	 }  
	         	 else int_UnitsAdjustedOffPeak_MDI = 0 ;
	          }
				    				 
	//          ------
	          
	//			
	//			int int_total_adj_kwh_peak = 0 ;
	
	          if(int_total_adj_kwh_peak != 0) {
	         	 if( int_total_kwh_net_peak != 0  ){
	//         		 int_UnitsAdjustedPeak_KWH = Math.round((int_UnitsAdjustedPeak_KWH / int_total_kwh_net_peak) * int_UnitsChargedPeak_KWH) ;
	         		 int_UnitsAdjustedPeak_KWH = (int) Math.round( ( new Double(int_total_adj_kwh_peak) /  new Double(int_total_kwh_net_peak) )    * int_UnitsChargedPeak_KWH  ) ;
	         		 int_total_calculated_kwh_pead = int_total_calculated_kwh_pead+int_UnitsAdjustedPeak_KWH ; 
	         	 }  
	         	 else int_UnitsAdjustedPeak_KWH = 0 ;
	          }
	          
	//			int int_total_adj_kvarh_peak = 0 ;
	
				
				  
	          if(int_total_adj_kvarh_peak != 0) {
	         	 if( int_total_kvarh_net_peak != 0  ){
	//         		 int_UnitsAdjustedPeak_KVARH = Math.round((int_UnitsAdjustedPeak_KVARH / int_total_kvarh_net_peak) * int_UnitsChargedPeak_KVARH) ;
	         		 int_UnitsAdjustedPeak_KVARH = (int) Math.round( ( new Double(int_total_adj_kvarh_peak) /  new Double(int_total_kvarh_net_peak) )    * int_UnitsChargedPeak_KVARH  ) ;
	         		 int_total_calculated_kvarh_pead = int_total_calculated_kvarh_pead+int_UnitsAdjustedPeak_KVARH ; 
	         	 }  
	         	 else int_UnitsAdjustedPeak_KVARH = 0 ;
	          }
	          
	//			int int_total_adj_mdi_peak = 0 ;
				
	          if(int_total_adj_mdi_peak != 0) {
	         	 if( int_total_mdi_net_peak != 0  ){
	//         		 int_UnitsAdjustedPeak_MDI = Math.round((int_UnitsAdjustedPeak_MDI / int_total_mdi_net_peak) * int_UnitsChargedPeak_MDI) ;
	         		 int_UnitsAdjustedPeak_MDI = (int) Math.round( ( new Double(int_total_adj_mdi_peak) /  new Double(int_total_mdi_net_peak) )    * int_UnitsChargedPeak_MDI  ) ;
	         		 int_total_calculated_mdi_pead = int_total_calculated_mdi_pead+int_UnitsAdjustedPeak_MDI ; 
	         	 }  
	         	 else int_UnitsAdjustedPeak_MDI = 0 ;
	          }
		 }
			      
                 if ( i==int_No_of_Months-1){
 
              	     int_UnitsAdjustedOffPeak_KWH = int_UnitsAdjustedOffPeak_KWH +  ( int_total_adj_kwh_Offpeak -  ( int_total_calculated_kwh_offpead)  ) ;                	 
                	 int_UnitsAdjustedOffPeak_KVARH = int_UnitsAdjustedOffPeak_KVARH +  ( int_total_adj_kvarh_Offpeak -  ( int_total_calculated_kvarh_offpead)  ) ;
                	 int_UnitsAdjustedOffPeak_MDI = int_UnitsAdjustedOffPeak_MDI +  ( int_total_adj_mdi_Offpeak -  ( int_total_calculated_mdi_offpead)  ) ;                	 
                	 int_UnitsAdjustedPeak_KWH =  int_UnitsAdjustedPeak_KWH+ ( int_total_adj_kwh_peak -  ( int_total_calculated_kwh_pead)  ) ;
                	 int_UnitsAdjustedPeak_KVARH =  int_UnitsAdjustedPeak_KVARH+ ( int_total_adj_kvarh_peak -  ( int_total_calculated_kvarh_pead)  ) ;
                	 int_UnitsAdjustedPeak_MDI =  int_UnitsAdjustedPeak_MDI+ ( int_total_adj_mdi_peak -  ( int_total_calculated_mdi_pead)  ) ; 
                 }
			int int_ConnectionType = 0 			, int_count2 = 0 ;
			int int_batch = 0 ;
			int int_voltPhaseWire = 0;
			int int_tariff = 0;
			String dou_STRN_NO = "" ;
			String dou_NTN = "" ;
//  change should check 
			int cust_is_etax_exmt=0;			
//			String query1 = "SELECT CUST_CONNECTIONTYPE,NVL(cust_is_etax_exmt,0) cust_is_etax_exmt, TRF_CODE FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF WHERE CUST_ID = "+p_custID+" ";
			// changing  cust_is_etax_exmt with atl file ..  2021-03-05 
			int int_iscurrent = 0 ;
//			int billlcyc_id_Ref= int_BillCycID ;
			String str_CheckisCurrent = " SELECT BILLCYC_ISCURRENT FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ID = "+int_BillCycID ;
			System.out.println("str_CheckisCurrent  is ....  "+str_CheckisCurrent) ;
			ResultSet rsltset  =  p_obj_UserData.pbl_stc_rst_executeQuery(str_CheckisCurrent);
			try
			{
				if(rsltset.next())
				{

					int_iscurrent = rsltset.getInt(1);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%% int_iscurrent==="+int_iscurrent);

					
				}
			}catch(Exception e){e.printStackTrace();}
			String tbl_md_customers = "" , CUST =  "" , billcyc_id = "" ;
			
			if (int_iscurrent == 0){
				tbl_md_customers = "TBL_ME_CUSTOMERS";
				CUST = "MCUST";
				billcyc_id = " AND MCUST_BILLCYC_ID_rEF = "+int_BillCycID ;
			}
			else {
				tbl_md_customers = "tbl_md_customers" ;
				CUST = "CUST";
			}
			System.out.println("CUST  is ... "+CUST) ;
			System.out.println("billcyc_id  is ... "+billcyc_id) ;
//			String query1 = "SELECT CUST_CONNECTIONTYPE,NVL(cust_is_etax_exmt,0) cust_is_etax_exmt, TRF_CODE FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF WHERE CUST_ID = "+p_custID+" ";  // Old logic change 2021-03-08
			String query2 = "SELECT "+CUST+"_CONNECTIONTYPE,NVL("+CUST+"_NTN,0) CUST_NTN, TRF_CODE , "+CUST+"_B_ID_rEF ,  "+CUST+"_STRN_NO  " +
					"FROM "+tbl_md_customers+" INNER JOIN TBL_MD_TARIFFS ON TRF_ID = "+CUST+"_TRF_ID_REF" +
							" WHERE "+CUST+"_ID = "+p_custID+""+billcyc_id+" ";
			System.out.println("query2  is   1111 "+query2) ;
            
			ResultSet rss_cust  =  p_obj_UserData.pbl_stc_rst_executeQuery(query2);
			try
			{
				if(rss_cust.next())
				{

					int_ConnectionType = rss_cust.getInt(1);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% int_ConnectionType==="+int_ConnectionType);
					dou_NTN = rss_cust.getString(2);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% dou_NTN==="+dou_NTN);
					int_tariff = rss_cust.getInt(3);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% int_tariff==="+int_tariff);
					int_batch = rss_cust.getInt(4);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% int_batch==="+int_batch);
					dou_STRN_NO = rss_cust.getString(5);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% dou_STRN_NO==="+dou_STRN_NO);
				}
			}catch(Exception e){e.printStackTrace();}
			int btchtype = 0 ;
//			p_obj_UserData.prt_vid_setQuery("select B_TYPE from tbl_md_batches where b_id = "+int_batch+" ");
//			btchtype =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1) );
			String query1 =  "" ;
//			if (btchtype == 1){
//				cust_is_etax_exmt =0 ;
//				p_obj_UserData.prt_vid_setQuery(" select count(*) from LESCOPROD.tbl_occupant_cnic_serialwise " +
//					" where ocs_billcyc_id_ref = "+int_BillCycID+" and ocs_cust_id_ref = "+p_custID+" and OCS_SR_NO < 6 ") ;			
//				cust_is_etax_exmt =  Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1) );
//			}
//			else {
            if(int_BillCycID >= 169 ){
            	query1 = 	
    					" SELECT  \n "+
    					" COUNT(DISTINCT ATL_NTN_NO)  \n "+
    					" FROM TBL_ATL_MASTER_DATA  \n "+
//    					" INNER JOIN VU_BILLINGSCHEDULE ON  UBS_BILLCYC_ID_REF =  ATL_BILLCYC_ID_REF AND UBS_BILLCYC_ID_REF = "+int_BillCycID+"  AND UBSD_B_ID_REF = "+int_batch+"   \n "+
    					" WHERE trim(ATL_NTN_NO) =     NVL(TRIM('"+dou_NTN+"'),'0')    \n "+        
//    					" AND TO_CHAR(UBSD_MRDATE,'YYYYMMDD') >= TO_CHAR(ATL_EFFECT_FROM,'YYYYMMDD')  \n "+
//    					" AND   TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  <= TO_CHAR(ATL_EFFECT_to,'YYYYMMDD')  " +
    					"AND NVL(ATL_NTN_NO,0) NOT LIKE '0' AND ATL_BILLCYC_ID_REF = "+int_BillCycID+"  \n " ;
			
            }
			
			
			if(int_BillCycID >= 144 && int_BillCycID <= 168 && int_iscurrent ==0  ){
			query1 = 	
					" SELECT  \n "+
					" COUNT(DISTINCT ATL_STRN_NO)  \n "+
					" FROM TBL_ATL_MASTER_DATA  \n "+
//					" INNER JOIN VU_BILLINGSCHEDULE ON  UBS_BILLCYC_ID_REF =  ATL_BILLCYC_ID_REF AND UBS_BILLCYC_ID_REF = "+int_BillCycID+"  AND UBSD_B_ID_REF = "+int_batch+"   \n "+
					" WHERE trim(ATL_STRN_NO) = trim('"+dou_STRN_NO+"')    \n "+        
//					" AND TO_CHAR(UBSD_MRDATE,'YYYYMMDD') >= TO_CHAR(ATL_EFFECT_FROM,'YYYYMMDD')  \n "+
//					" AND  TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  <= TO_CHAR(ATL_EFFECT_to,'YYYYMMDD')  " +
					"AND NVL(ATL_STRN_NO,0) <> 0 AND ATL_BILLCYC_ID_REF = "+int_BillCycID+" \n " ;
			}

			if(int_BillCycID < 144){
			  query1 = "SELECT COUNT(*)  FROM "+tbl_md_customers+"  \n " +
			  		"INNER JOIN TBL_MD_TARIFFS ON TRF_ID = "+CUST+"_TRF_ID_REF \n "  +
			  				" WHERE  nvl("+CUST+"_is_etax_exmt,0) = 1  AND  "+CUST+"_ID = "+p_custID+" "+billcyc_id+" ";
			}
				
			
//			changing  cust_is_etax_exmt with atl file ..  2021-03-05  end here 			
		

			System.out.println("Query1 ***************  :"+query1);
			ResultSet rss1  =  p_obj_UserData.pbl_stc_rst_executeQuery(query1);
			try
			{
				if(rss1.next())
				{

					int_count2 = rss1.getInt(1);
					
				}
			}catch(Exception e){e.printStackTrace();}
			
			if(int_count2 > 0) {
				cust_is_etax_exmt = 1;
			}
			else cust_is_etax_exmt = 0 ;
//			}
			
			System.out.println(" 111 ***      int_count is  "+int_count2+"  and cust_is_etax_exmt is    "+cust_is_etax_exmt) ;
			System.out.println("int_count is  "+int_count2+"  and cust_is_etax_exmt is    "+cust_is_etax_exmt) ;
			
			 query = "SELECT MT_VOLTSPHASEWIRES "+
					" FROM tbl_md_metertypes "+
					" inner join tbl_md_customermeterdetails on CMD_MT_ID_REF=MT_ID AND CMD_METER_ID = ( select max(CMD_METER_ID) From tbl_md_customermeterdetails where cmd_cust_id_Ref = "+p_custID+" and cmd_setno = 1 and cmd_metercategory = 1) "+
					" WHERE CMD_SETNO = 1 AND CMD_CUST_ID_REF = "+p_custID+" ";

			System.out.println("Query :"+query);
			ResultSet rs  =  p_obj_UserData.pbl_stc_rst_executeQuery(query);
			try
			{
				if(rs.next())
				{
					int_voltPhaseWire = rs.getInt(1);
					System.out.println("%%%%%%%%%%%%%%%%%%%%%%%%% int_voltPhaseWire==="+int_voltPhaseWire);
				}
			}catch(Exception e){e.printStackTrace();}

			double dbl_ED = 0;
			double dbl_GST = 0;
			double dbl_GST_Subsidy = 0;
			double dbl_NJS = 0;
			double dbl_VariableCharges = 0;
			double dbl_IncomeTax = 0;
			double dbl_EITTax = 0;
			double dbl_FTax = 0;
			double dbl_SalesTax = 0;
			double dbl_SeasonalCharges = 0;
			double dbl_AgriSubPrv = 0;
			double dbl_AgriSubFed = 0;
			double dbl_AgriTODRelief = 0;
			double dbl_EQSur = 0;
		
			//			double dbl_ITSur = 0;
			double dbl_TotalAdjustmentAmount = 0;
			double dbl_FixedCharges = 0;
			double dbl_LPF = 0;
			double dbl_MeterRent = 0;
			double dbl_ServiceRent = 0;
			double dbl_LPSurcharge = 0;
			double dbl_adv_it = 0 ;
			double dbl_st_retailer = 0;
			double dbl_it_stealmelters = 0;
			double dbl_dssur = 0;
			double dbl_uofsur = 0;

			// added here by aq

			double dbl_fcsur = 0;
			double dbl_trsur = 0;

			// end here

			// added here by aq 12 2 2015
			double dbl_AgrTariffSub   = 0;
			double dbl_AgrFixSub      = 0;
			double dbl_AgrGSTSub      = 0;

			//end here

			double dbl_ED_previous = 0;
			double dbl_GST_previous = 0;
			double dbl_GST_Subsidy_previous = 0;
			double dbl_NJS_previous = 0;
			double dbl_VariableCharges_previous = 0;
			double dbl_IncomeTax_previous = 0;
			double dbl_EITTax_previous = 0;
			double dbl_FTax_previous = 0;
			double dbl_SalesTax_previous = 0;
			double dbl_SeasonalCharges_previous = 0;
			double dbl_AgriSubPrv_previous = 0;
			double dbl_AgriSubFed_previous = 0;
			double dbl_AgriTODRelief_previous = 0;
			double dbl_EQSur_previous = 0;
			double dbl_ITSur_previous = 0;
			double dbl_FixedCharges_previous = 0;
			double dbl_LPF_previous = 0;
			double dbl_MeterRent_previous = 0;
			double dbl_ServiceRent_previous = 0;
			double dbl_LPSurcharge_previous = 0;
			double dbl_adv_it_previous = 0 ;
			double dbl_st_retailer_previous = 0;
			double dbl_it_stealmelters_previous = 0;
			double dbl_dssur_previous = 0;
			double dbl_uofsur_previous = 0;

			// added here by aq
			double dbl_fcsur_previous = 0;
			double dbl_trsur_previous = 0;
			//end here


			// added here by aq 12 02 2015
			double dbl_AgrTariffSub_previous = 0;
			double dbl_AgrFixSub_previous = 0;
			double dbl_AgrGSTSub_previous = 0;
			//end here


			double dbl_ED_present = 0;
			double dbl_GST_present = 0;
			double dbl_GST_Subsidy_present = 0;
			double dbl_NJS_present = 0;
			double dbl_VariableCharges_present = 0;
			double dbl_IncomeTax_present = 0;
			double dbl_EITTax_present = 0;
			double dbl_FTax_present = 0;
			double dbl_SalesTax_present = 0;
			double dbl_SeasonalCharges_present = 0;
			double dbl_AgriSubPrv_present = 0;
			double dbl_AgriSubFed_present = 0;
			double dbl_AgriTODRelief_present = 0;
			double dbl_EQSur_present = 0;
			double dbl_ITSur_present = 0;
			double dbl_FixedCharges_present = 0;
			double dbl_LPF_present = 0;
			double dbl_MeterRent_present = 0;
			double dbl_ServiceRent_present = 0;
			double dbl_LPSurcharge_present = 0;
			double dbl_adv_it_present = 0 ;
			double dbl_st_retailer_present = 0;
			double dbl_it_stealmelters_present = 0;

			double dbl_dssur_present = 0;
			double dbl_uofsur_present = 0;

			// added here by aq
			double dbl_fcsur_present = 0;
			double dbl_trsur_present = 0;
			// end here

			// added here by aq 12 02 2015
			double dbl_AgrTariffSub_present = 0;
			double dbl_AgrFixSub_present    = 0;
			double dbl_AgrGSTSub_present    = 0;
			double dbl_previous_ind_rebate	= 0;
			double dbl_present_ind_rebate	= 0;
			double dbl_ind_rebate	= 0;
			//end here
			// adding by Najib 26-09-17
			double dbl_additional_sal_tax_present = 0;
			double dbl_additional_sal_tax_previous = 0 ;
			double dbl_additional_sal_tax = 0 ;


			//			---------- Adding new components here 2019-02-20   adding zero rated industrial consumer adjustments 

			//		 double 	 dbl_ZRIR_VAR,


			double dbl_ZRIR_VAR_present = 0;
			double dbl_ZRIR_VAR_previous = 0 ;
			double dbl_ZRIR_VAR = 0 ;

			double dbl_ZRIR_FIX_present = 0;
			double dbl_ZRIR_FIX_previous = 0 ;
			double dbl_ZRIR_FIX = 0 ;

			double dbl_ZRIR_NJS_present = 0;
			double dbl_ZRIR_NJS_previous = 0 ;
			double dbl_ZRIR_NJS = 0 ;

			double dbl_ZRIR_SEASIONAL_present = 0;
			double dbl_ZRIR_SEASIONAL_previous = 0 ;
			double dbl_ZRIR_SEASIONAL = 0 ;

			double dbl_ZRIR_FC_present = 0;
			double dbl_ZRIR_FC_previous = 0 ;
			double dbl_ZRIR_FC = 0 ;
			// ADDING AQTA1 , 2,3 AND ZRIR_ADMC
			double dbl_ZRIR_AQTA1_present = 0;
			double dbl_ZRIR_AQTA1_previous = 0 ;
			double dbl_ZRIR_AQTA1 = 0 ;
			
			double dbl_ZRIR_AQTA2_present = 0;
			double dbl_ZRIR_AQTA2_previous = 0 ;
			double dbl_ZRIR_AQTA2 = 0 ;
			
			double dbl_ZRIR_AQTA3_present = 0;
			double dbl_ZRIR_AQTA3_previous = 0 ;
			double dbl_ZRIR_AQTA3 = 0 ;
			
			
		   double 	dbl_ISP2_TARIFF_DIFF = 0 ;
		   double 	dbl_ISP2_TARIFF_DIFF_present = 0 ;
		   double 	dbl_ISP2_TARIFF_DIFF_previous = 0 ;
		   
		   		   
		   double   dbl_PMREL22_DIFF = 0 ;
		   double 	dbl_PMREL22_present = 0 ;
		   double 	dbl_PMREL22_previous = 0 ;
		   
//		   WDI25_VAR
//		   WDI25_FCSUR
//		   WDI25_AQTA
		   
		   double   dbl_WDI25_VAR = 0 ;
		   double 	dbl_WDI25_VAR_present = 0 ;
		   double 	dbl_WDI25_VAR_previous = 0 ;
		   
		   
//		   --- using only for 3 WDI PACKAGE 
		   double   dbl_WE_USPS_KWH_UNIT1 = 0 ;
		   double 	dbl_WE_USPS_KWH_UNIT1_present = 0 ;
		   double 	dbl_WE_USPS_KWH_UNIT1_previous = 0 ;
		   
		   double   dbl_WE_USPS_KWH_UNIT2 = 0 ;
		   double 	dbl_WE_USPS_KWH_UNIT2_present = 0 ;
		   double 	dbl_WE_USPS_KWH_UNIT2_previous = 0 ;
		   
		   
		   
		   double   dbl_WDI25_FCSUR = 0 ;
		   double 	dbl_WDI25_FCSUR_present = 0 ;
		   double 	dbl_WDI25_FCSUR_previous = 0 ;
		   
		   double   dbl_WDI25_AQTA = 0 ;
		   double 	dbl_WDI25_AQTA_present = 0 ;
		   double 	dbl_WDI25_AQTA_previous = 0 ;
		   
		   double 	dbl_ISP2_RELIEF = 0 ;
		   double 	dbl_ISP2_RELIEF_present = 0 ;
		   double 	dbl_ISP2_RELIEF_previous = 0 ;
		   
		   double 	dbl_UMPL_VAR = 0 ;
		   double 	dbl_UMPL_VAR_present = 0 ;
		   double 	dbl_UMPL_VAR_previous = 0 ;
		   
		   double 	dbl_UMPL_AQTA = 0 ;
		   double 	dbl_UMPL_AQTA_present = 0 ;
		   double 	dbl_UMPL_AQTA_previous = 0 ;
		   
		   double 	dbl_UMPL_AQTA7 = 0 ;
		   double 	dbl_UMPL_AQTA7_present = 0 ;
		   double 	dbl_UMPL_AQTA7_previous = 0 ;
		   
		   double 	dbl_ISP2_DISCOUNT = 0 ;
		   double 	dbl_ISP2_DISCOUNT_present = 0 ;
		   double 	dbl_ISP2_DISCOUNT_previous = 0 ;
		   
		   double 	dbl_ISP2_AQTA3 = 0 ;
		   double 	dbl_ISP2_AQTA3_present = 0 ;
		   double 	dbl_ISP2_AQTA3_previous = 0 ;
		   
		   double 	dbl_ISP2_AQTA4 = 0 ;
		   double 	dbl_ISP2_AQTA4_present = 0 ;
		   double 	dbl_ISP2_AQTA4_previous = 0 ;
		   
		   double 	dbl_ISP2_AQTA5 = 0 ;
		   double 	dbl_ISP2_AQTA5_present = 0 ;
		   double 	dbl_ISP2_AQTA5_previous = 0 ;
		   
		   double 	dbl_ISP2_AQTA7 = 0 ;
		   double 	dbl_ISP2_AQTA7_present = 0 ;
		   double 	dbl_ISP2_AQTA7_previous = 0 ;
		   
//		   double 	dbl_ISP2_AQTA5 = 0 ;
//		   double 	dbl_ISP2_AQTA5_present = 0 ;
//		   double 	dbl_ISP2_AQTA5_previous = 0 ;
		   
			
			
			
			
			
			
			
			
			
			
			
			double dbl_ZRIR_AQTA4_present = 0;
			double dbl_ZRIR_AQTA4_previous = 0 ;
			double dbl_ZRIR_AQTA4 = 0 ;
			
			double dbl_ZRIR_AQTA5_present = 0;
			double dbl_ZRIR_AQTA5_previous = 0 ;
			double dbl_ZRIR_AQTA5 = 0 ;
			
			double dbl_ZRIR_AQTA7_present = 0;
			double dbl_ZRIR_AQTA7_previous = 0 ;
			double dbl_ZRIR_AQTA7 = 0 ;
			
			double dbl_ZRIR_ADMC_present = 0;
			double dbl_ZRIR_ADMC_previous = 0 ;
			double dbl_ZRIR_ADMC = 0 ;
			
			
			// 

			double dbl_AQTA_present = 0;
			double dbl_AQTA_previous = 0 ;
			double dbl_AQTA = 0 ;
			
			double dbl_AQTA2_present = 0;
			double dbl_AQTA2_previous = 0 ;
			double dbl_AQTA2 = 0 ;
			
			double dbl_ADMC_present = 0;
			double dbl_ADMC_previous = 0 ;
			double dbl_ADMC = 0 ;
			
			double dbl_AQTA3_present = 0;
			double dbl_AQTA3_previous = 0 ;
			double dbl_AQTA3 = 0 ;
			
			double dbl_AQTA4_present = 0;
			double dbl_AQTA4_previous = 0 ;
			double dbl_AQTA4 = 0 ;
			
			double dbl_AQTA5_present = 0;
			double dbl_AQTA5_previous = 0 ;
			double dbl_AQTA5 = 0 ;
			
			double dbl_AQTA7_present = 0;
			double dbl_AQTA7_previous = 0 ;
			double dbl_AQTA7 = 0 ;


			//			------------

			
            
            
            
            

			int	int_UnitsToBeCharged_OffPeak_KWH_1 = 0 ,int_UnitsToBeCharged_OffPeak_KVARH_1 = 0,int_UnitsToBeCharged_OffPeak_MDI_1 = 0,
					int_UnitsToBeCharged_Peak_KWH_1 = 0,int_UnitsToBeCharged_Peak_KVARH_1 = 0,int_UnitsToBeCharged_Peak_MDI_1 = 0;


			// CTA 
			//			int int_UnitsToBeCharged_OffPeak_KWH_NM = 0;
			//			int int_UnitsToBeCharged_OffPeak_KVARH_NM = 0;
			//			int int_UnitsToBeCharged_OffPeak_MDI_NM = 0;
			//			int int_UnitsToBeCharged_Peak_KWH_NM = 0;
			//			int int_UnitsToBeCharged_Peak_KVARH_NM = 0;
			//			int int_UnitsToBeCharged_Peak_MDI_NM = 0;

			// for net metering new veriable  2019-08-21

			double dbl_VariableCharges_present_nm  = 0 ;


			// for net metering new veriable  ending here 


			//			int int_UnitsToBeCharged = int_UnitsCharged + int_UnitsAdjusted;
			if(int_cta_id_Ref==1){
				System.out.println("1  int_cta_id_Ref  is =  "+int_cta_id_Ref) ;	

				int_UnitsToBeCharged_OffPeak_KWH = int_UnitsChargedOffPeak_KWH + int_UnitsAdjustedOffPeak_KWH;
				int_UnitsToBeCharged_OffPeak_KVARH = int_UnitsChargedOffPeak_KVARH + int_UnitsAdjustedOffPeak_KVARH;
				int_UnitsToBeCharged_OffPeak_MDI = int_UnitsChargedOffPeak_MDI + int_UnitsAdjustedOffPeak_MDI;
				int_UnitsToBeCharged_Peak_KWH = int_UnitsChargedPeak_KWH + int_UnitsAdjustedPeak_KWH;
				int_UnitsToBeCharged_Peak_KVARH = int_UnitsChargedPeak_KVARH + int_UnitsAdjustedPeak_KVARH;
				int_UnitsToBeCharged_Peak_MDI = int_UnitsChargedPeak_MDI + int_UnitsAdjustedPeak_MDI;
				
				System.out.println("int_UnitsToBeCharged_Peak_MDI ()() =  "+int_UnitsToBeCharged_Peak_MDI) ;
				System.out.println("int_UnitsChargedPeak_MDI ()() =  "+int_UnitsChargedPeak_MDI) ;
				System.out.println("int_UnitsAdjustedPeak_MDI ()() =  "+int_UnitsAdjustedPeak_MDI) ;

				// CTA 

				//			 int_UnitsToBeCharged_OffPeak_KWH_NM = int_UnitsAdjustedOffPeak_KWH_NM;
				//			 int_UnitsToBeCharged_OffPeak_KVARH_NM = int_UnitsAdjustedOffPeak_KVARH_NM;
				//			 int_UnitsToBeCharged_OffPeak_MDI_NM = int_UnitsAdjustedOffPeak_MDI_NM;
				//			 int_UnitsToBeCharged_Peak_KWH_NM = int_UnitsAdjustedPeak_KWH_NM;
				//			 int_UnitsToBeCharged_Peak_KVARH_NM = int_UnitsAdjustedPeak_KVARH_NM;
				//			 int_UnitsToBeCharged_Peak_MDI_NM = int_UnitsAdjustedPeak_KVARH_NM;


				// CTA END 
				// Queries to get components for 2 years tariff rates
				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
						" "+p_custID+","+int_BillCycID+", "+
						" "+int_UnitsChargedOffPeak_KWH+","+int_UnitsChargedOffPeak_KVARH+","+int_UnitsChargedOffPeak_MDI+", "+
						" "+int_UnitsChargedPeak_KWH+","+int_UnitsChargedPeak_KVARH+","+int_UnitsChargedPeak_MDI+", "+
						" 0,0,0, "+
//						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ))";
                      " "+int_voltPhaseWire+",1,0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1," +
                      		"'"+str_CATEGORY_LIST+"', " +
//                         "'"+(str_CATEGORY_LIST == "F" ? "A" : str_CATEGORY_LIST)+"' ," +
                      		" 0,0,0 , "+unitsAdjusted +" ))";
//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
//						" "+p_custID+","+int_BillCycID+", "+
//						" "+int_UnitsChargedOffPeak_KWH+","+int_UnitsChargedOffPeak_KVARH+","+int_UnitsChargedOffPeak_MDI+", "+
//						" "+int_UnitsChargedPeak_KWH+","+int_UnitsChargedPeak_KVARH+","+int_UnitsChargedPeak_MDI+", "+
//						" 0,0,0, "+
//						" "+int_voltPhaseWire+",1,0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ))";
//				
				System.out.println("Query  call for cp52 adjustments with cta :"+query);
			}
			if(int_cta_id_Ref==0){
				System.out.println("0  int_cta_id_Ref  is "+int_cta_id_Ref) ;	

				int_UnitsToBeCharged_OffPeak_KWH = int_UnitsChargedOffPeak_KWH + int_UnitsAdjustedOffPeak_KWH;
				int_UnitsToBeCharged_OffPeak_KVARH = int_UnitsChargedOffPeak_KVARH + int_UnitsAdjustedOffPeak_KVARH;
				int_UnitsToBeCharged_OffPeak_MDI = int_UnitsChargedOffPeak_MDI + int_UnitsAdjustedOffPeak_MDI;
				int_UnitsToBeCharged_Peak_KWH = int_UnitsChargedPeak_KWH + int_UnitsAdjustedPeak_KWH;
				int_UnitsToBeCharged_Peak_KVARH = int_UnitsChargedPeak_KVARH + int_UnitsAdjustedPeak_KVARH;
				int_UnitsToBeCharged_Peak_MDI = int_UnitsChargedPeak_MDI + int_UnitsAdjustedPeak_MDI;
				
				

				// Queries to get components for 2 years tariff rates
				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
						" "+p_custID+","+int_BillCycID+", "+
						" "+int_UnitsChargedOffPeak_KWH+","+int_UnitsChargedOffPeak_KVARH+","+int_UnitsChargedOffPeak_MDI+", "+
						" "+int_UnitsChargedPeak_KWH+","+int_UnitsChargedPeak_KVARH+","+int_UnitsChargedPeak_MDI+", "+
						" 0,0,0, "+
//						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ))";
                      " "+int_voltPhaseWire+",1,0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ,  0,0,0 , "+unitsAdjusted +" ))";
//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
//						" "+p_custID+","+int_BillCycID+", "+
//						" "+int_UnitsChargedOffPeak_KWH+","+int_UnitsChargedOffPeak_KVARH+","+int_UnitsChargedOffPeak_MDI+", "+
//						" "+int_UnitsChargedPeak_KWH+","+int_UnitsChargedPeak_KVARH+","+int_UnitsChargedPeak_MDI+", "+
//						" 0,0,0, "+
//						" "+int_voltPhaseWire+",1,0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ))";
//			
				
				System.out.println("Query  call for  cp52 adjustments  :"+query);
			}
			//			if(int_cta_id_Ref==1){
			//				 int_UnitsToBeCharged_OffPeak_KWH = int_UnitsChargedOffPeak_KWH + int_UnitsAdjustedOffPeak_KWH+int_UnitsAdjustedOffPeak_KWH_NM;
			//				 int_UnitsToBeCharged_OffPeak_KVARH = int_UnitsChargedOffPeak_KVARH + int_UnitsAdjustedOffPeak_KVARH+int_UnitsAdjustedOffPeak_KVARH_NM;
			//				 int_UnitsToBeCharged_OffPeak_MDI = int_UnitsChargedOffPeak_MDI + int_UnitsAdjustedOffPeak_MDI+int_UnitsAdjustedOffPeak_MDI_NM;
			//				 int_UnitsToBeCharged_Peak_KWH = int_UnitsChargedPeak_KWH + int_UnitsAdjustedPeak_KWH+int_UnitsAdjustedOffPeak_MDI_NM;
			//				 int_UnitsToBeCharged_Peak_KVARH = int_UnitsChargedPeak_KVARH + int_UnitsAdjustedPeak_KVARH+int_UnitsAdjustedOffPeak_MDI_NM;
			//				 int_UnitsToBeCharged_Peak_MDI = int_UnitsChargedPeak_MDI + int_UnitsAdjustedPeak_MDI+int_UnitsAdjustedPeak_MDI_NM;
			//
			//				// Queries to get components for 2 years tariff rates
			//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
			//						" "+p_custID+","+int_BillCycID+", "+
			//						" "+int_UnitsChargedOffPeak_KWH+","+int_UnitsChargedOffPeak_KVARH+","+int_UnitsChargedOffPeak_MDI+", "+
			//						" "+int_UnitsChargedPeak_KWH+","+int_UnitsChargedPeak_KVARH+","+int_UnitsChargedPeak_MDI+", "+
			//						" 0,0,0, "+
			//						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ))";
			//				System.out.println("Query  call for cp52 adjustments :"+query);
			//				}




          

			ResultSet rst  =  p_obj_UserData.pbl_stc_rst_executeQuery(query);
			
			
			
			

			try
			{
				if(rst.next())
				{
					dbl_previous_ind_rebate = rst.getDouble("REBATE")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_previous_ind_rebate"+dbl_previous_ind_rebate);
					dbl_ED_previous = rst.getDouble(4)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ED_previous"+dbl_ED_previous);
					dbl_GST_previous = rst.getDouble(6)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_GST_previous"+dbl_GST_previous);
					dbl_GST_Subsidy_previous = rst.getDouble(8)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_GST_Subsidy_previous"+dbl_GST_Subsidy_previous);
					dbl_NJS_previous = rst.getDouble(18)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_NJS_previous"+dbl_NJS_previous);
					dbl_VariableCharges_previous = rst.getDouble(14)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_VariableCharges_previous"+dbl_VariableCharges_previous);
					dbl_IncomeTax_previous = rst.getDouble(3)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_IncomeTax_previous"+dbl_IncomeTax_previous);
					/////////////////////////////////////////////////////////////////////////////////////////
					////BY: AHMAD SHEERAZ
					////DATED: 30-08-13
					////UPDATE: ADD EITTax Adjustment field similar to WithHolding income tax field
					/////////////////////////////////////////////////////////////////////////////////////////

					dbl_EITTax_previous = rst.getDouble(31)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_EITTax_previous"+dbl_EITTax_previous);

					////DATED: 16-09-13
					////UPDATE: ADD Component similar to ETax.
					///////////////////////////////END UPDATE////////////////////////////////////////////////

					dbl_FTax_previous = rst.getDouble(32)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_FTax_previous"+dbl_FTax_previous);

					///////////////////////////////////////////////////////////////////////////////////
					dbl_SalesTax_previous = rst.getDouble(20)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_SalesTax_previous"+dbl_SalesTax_previous);
					dbl_SeasonalCharges_previous = rst.getDouble(24)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_SeasonalCharges_previous"+dbl_SeasonalCharges_previous);
					dbl_AgriSubPrv_previous = rst.getDouble(16)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriSubPrv_previous"+dbl_AgriSubPrv_previous);
					dbl_AgriSubFed_previous = rst.getDouble(27)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriSubFed_previous"+dbl_AgriSubFed_previous);
					dbl_AgriTODRelief_previous = rst.getDouble(26)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriTODRelief_previous"+dbl_AgriTODRelief_previous);
					dbl_EQSur_previous = rst.getDouble(29)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_EQSur_previous"+dbl_EQSur_previous);
					dbl_ITSur_previous = rst.getDouble(30)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ITSur_previous"+dbl_ITSur_previous);
					dbl_FixedCharges_previous = rst.getDouble(10)*-1;
					System.out.println("$$$$$$$$$$$$$$  dbl_FixedCharges_previous"+dbl_FixedCharges_previous);
					dbl_LPF_previous  = rst.getDouble(11)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_LPF_previous"+dbl_LPF_previous );
					dbl_MeterRent_previous  = rst.getDouble(1)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_MeterRent_previous "+dbl_MeterRent_previous );
					dbl_ServiceRent_previous  = rst.getDouble(2)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ServiceRent_previous "+dbl_ServiceRent_previous );
					dbl_LPSurcharge_previous  = rst.getDouble(9)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_LPSurcharge_previous "+dbl_LPSurcharge_previous );
					//..................................................... by AQ................................
					dbl_adv_it_previous  = rst.getDouble(38)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_adv_it_previous "+dbl_adv_it_previous );	
					dbl_st_retailer_previous  = rst.getDouble(39)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_st_retailer_previous "+dbl_st_retailer_previous );
					dbl_it_stealmelters_previous  = rst.getDouble(40)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_it_stealmelters_previous "+dbl_it_stealmelters_previous );	

					dbl_dssur_previous  = rst.getDouble(33)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_dssur_previous "+dbl_dssur_previous );
					dbl_uofsur_previous  = rst.getDouble(35)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_uofsur_previous "+dbl_uofsur_previous );	

					// new components 7 2 2015

					dbl_fcsur_previous  = rst.getDouble("FCSUR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_fcsur_previous "+dbl_fcsur_previous );
					dbl_trsur_previous  = rst.getDouble("TRSUR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_trsur_previous "+dbl_trsur_previous );

					//.....................................................end here by AQ................................

					// added here by Aq 12 02 2015	
					//	PVT_AGR_GST_SBDY , PVT_AGR_FIX_SBDY , PVT_AGR_TRF_SBDY

					dbl_AgrTariffSub_previous = rst.getDouble("PVT_AGR_TRF_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrTariffSub_previous "+dbl_AgrTariffSub_previous );
					dbl_AgrFixSub_previous  = rst.getDouble("PVT_AGR_FIX_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrFixSub_previous "+dbl_AgrFixSub_previous );
					dbl_AgrGSTSub_previous = rst.getDouble("PVT_AGR_GST_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrGSTSub_previous "+dbl_AgrGSTSub_previous );
					// ADDING ADDATIONAL SALE TAX BY NAJIB 26-09-17 
					dbl_additional_sal_tax_previous = rst.getDouble("ASTAX_CHRG")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_additional_sal_tax_previous "+dbl_additional_sal_tax_previous );
					//						------------------------  adding here ZARIR Components 

					dbl_ZRIR_VAR_previous  = rst.getDouble("ZRIR_VAR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_VAR_previous  "+dbl_ZRIR_VAR_previous  );

					dbl_ZRIR_FIX_previous  = rst.getDouble("ZRIR_FIX")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_FIX_previous  "+dbl_ZRIR_FIX_previous  );

					dbl_ZRIR_SEASIONAL_previous   = rst.getDouble("ZRIR_SEASONAL")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_SEASIONAL_previous   "+dbl_ZRIR_SEASIONAL_previous   );

					dbl_ZRIR_NJS_previous   = rst.getDouble("ZRIR_NJS")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_NJS_previous   "+dbl_ZRIR_NJS_previous   );

					dbl_ZRIR_FC_previous   = rst.getDouble("ZRIR_FC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_FC_previous   "+dbl_ZRIR_FC_previous   );
					// 2020-05-07
					
					dbl_ZRIR_AQTA1_previous   = rst.getDouble("ZRIR_AQTA1")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA1_previous   "+dbl_ZRIR_AQTA1_previous   );
					
					dbl_ZRIR_AQTA2_previous   = rst.getDouble("ZRIR_AQTA2")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA2_previous   "+dbl_ZRIR_AQTA2_previous   );
					
					dbl_ZRIR_AQTA3_previous   = rst.getDouble("ZRIR_AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA3_previous   "+dbl_ZRIR_AQTA3_previous   );
				//	-------------
					dbl_ISP2_TARIFF_DIFF_previous   = rst.getDouble("ISP2_TARIFF_DIFF")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_TRFDIF_previous   "+dbl_ISP2_TARIFF_DIFF_previous   );
					
					
//					-------------
					dbl_PMREL22_previous   = rst.getDouble("PMREL22")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_PMREL22_previous   "+dbl_PMREL22_previous   );
					
					dbl_WDI25_VAR_previous   = rst.getDouble("WDI25_VAR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_VAR_previous   "+dbl_WDI25_VAR_previous   );
					
					
					dbl_WE_USPS_KWH_UNIT1_previous   = rst.getDouble("WE_USPS_KWH_UNIT1");
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WE_USPS_KWH_UNIT1_previous   "+dbl_WE_USPS_KWH_UNIT1_previous   );
					
					dbl_WE_USPS_KWH_UNIT2_previous   = rst.getDouble("WE_USPS_KWH_UNIT2");
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WE_USPS_KWH_UNIT2_previous   "+dbl_WE_USPS_KWH_UNIT2_previous   );
					
					dbl_WDI25_FCSUR_previous   = rst.getDouble("WDI25_FC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_FCSUR_previous   "+dbl_WDI25_FCSUR_previous   );
					
					dbl_WDI25_AQTA_previous   = rst.getDouble("WDI25_AQTA")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_AQTA_previous   "+dbl_WDI25_AQTA_previous   );

					dbl_ISP2_RELIEF_previous   = rst.getDouble("ISP2_RELIEF")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_RELIEF_previous   "+dbl_ISP2_RELIEF_previous   );
					
					dbl_UMPL_VAR_previous   = rst.getDouble("USPS")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_VAR_previous   "+dbl_UMPL_VAR_previous   );
					
					dbl_UMPL_AQTA_previous   = rst.getDouble("UMPL_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_AQTA_previous   "+dbl_UMPL_AQTA_previous   );
					
					dbl_UMPL_AQTA7_previous   = rst.getDouble("UMPL_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_AQTA7_previous   "+dbl_UMPL_AQTA7_previous   );
					
					dbl_ISP2_DISCOUNT_previous   = rst.getDouble("ISP2_DISCOUNT")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_DISCOUNT_previous   "+dbl_ISP2_DISCOUNT_previous   );
					
					dbl_ISP2_AQTA3_previous   = rst.getDouble("ISP2_AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA3_previous   "+dbl_ISP2_AQTA3_previous   );
					
					dbl_ISP2_AQTA4_previous   = rst.getDouble("ISP2_AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA4_previous   "+dbl_ISP2_AQTA4_previous   );
					
					dbl_ISP2_AQTA5_previous   = rst.getDouble("ISP2_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA5_previous   "+dbl_ISP2_AQTA5_previous   );
					
					dbl_ISP2_AQTA7_previous   = rst.getDouble("ISP2_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA7_previous   "+dbl_ISP2_AQTA7_previous   );
//					------------- end here 
					dbl_ZRIR_AQTA4_previous   = rst.getDouble("ZRIR_AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA4_previous   "+dbl_ZRIR_AQTA4_previous   );
					
					dbl_ZRIR_AQTA5_previous   = rst.getDouble("ZRIR_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA5_previous   "+dbl_ZRIR_AQTA5_previous   );
					
					dbl_ZRIR_AQTA7_previous   = rst.getDouble("ZRIR_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA7_previous   "+dbl_ZRIR_AQTA7_previous   );
					
					dbl_ZRIR_ADMC_previous   = rst.getDouble("ZRIR_ADMC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_ADMC_previous   "+dbl_ZRIR_ADMC_previous   );
					
                  // END 2020-05-07
					dbl_AQTA_previous    = rst.getDouble("AQTA")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA_previous   "+dbl_AQTA_previous   );
					
					dbl_AQTA2_previous    = rst.getDouble("AQTA2")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA2_previous   "+dbl_AQTA2_previous   );
					

					dbl_AQTA3_previous    = rst.getDouble("AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA3_previous   "+dbl_AQTA3_previous   );
					
					dbl_AQTA4_previous    = rst.getDouble("AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA4_previous   "+dbl_AQTA4_previous   );
					
					dbl_AQTA5_previous    = rst.getDouble("AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA5_previous   "+dbl_AQTA5_previous   );
					
					dbl_AQTA7_previous    = rst.getDouble("AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA7_previous   "+dbl_AQTA7_previous   );
					
					dbl_ADMC_previous    = rst.getDouble("ADMC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ADMC_previous   "+dbl_ADMC_previous   );

				}
			}catch(Exception e){e.printStackTrace();}

			if(int_cta_id_Ref==0){
				System.out.println(" CTA ID with 0 IS ..........   "+int_cta_id_Ref) ;
				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
						" "+p_custID+","+int_BillCycID+", "+
						" "+int_UnitsToBeCharged_OffPeak_KWH+","+int_UnitsToBeCharged_OffPeak_KVARH+","+int_UnitsToBeCharged_OffPeak_MDI+", "+
						" "+int_UnitsToBeCharged_Peak_KWH+","+int_UnitsToBeCharged_Peak_KVARH+","+int_UnitsToBeCharged_Peak_MDI+", "+
						" 0,0,0, "+
//						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"'  ))";
                       " "+int_voltPhaseWire+",1,0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' ,  0,0,0 , "+unitsAdjusted +" ))";
//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
//						" "+p_custID+","+int_BillCycID+", "+
//						" "+int_UnitsToBeCharged_OffPeak_KWH+","+int_UnitsToBeCharged_OffPeak_KVARH+","+int_UnitsToBeCharged_OffPeak_MDI+", "+
//						" "+int_UnitsToBeCharged_Peak_KWH+","+int_UnitsToBeCharged_Peak_KVARH+","+int_UnitsToBeCharged_Peak_MDI+", "+
//						" 0,0,0, "+
//						" "+int_voltPhaseWire+",1,0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"'  ))";
		
			}
			if(int_cta_id_Ref==1){


				System.out.println("  str_UnitsAdjustedOffPeak_KWH_NM ****** __1.2____ "+str_UnitsAdjustedOffPeak_KWH_NM) ;
				System.out.println(" str_UnitsAdjustedOffPeak_KVARH_NM ******__1.2____ "+str_UnitsAdjustedOffPeak_KVARH_NM) ;
				System.out.println(" str_UnitsAdjustedOffPeak_MDI_NM ******___1.2___ "+str_UnitsAdjustedOffPeak_MDI_NM) ;

				System.out.println(" str_UnitsAdjustedPeak_KWH_NM ******___1.2___ "+str_UnitsAdjustedPeak_KWH_NM) ;
				System.out.println(" str_UnitsAdjustedPeak_KVARH_NM ******_1.2_____ "+str_UnitsAdjustedPeak_KVARH_NM) ;
				System.out.println(" str_UnitsAdjustedPeak_MDI_NM ******___1.2___ "+str_UnitsAdjustedPeak_MDI_NM) ;



				System.out.println("  int_UnitsAdjustedOffPeak_KWH_NM ******______ "+int_UnitsAdjustedOffPeak_KWH_NM) ;
				System.out.println(" int_UnitsAdjustedOffPeak_KVARH_NM ******______ "+int_UnitsAdjustedOffPeak_KVARH_NM) ;
				System.out.println(" int_UnitsAdjustedOffPeak_MDI_NM ******______ "+int_UnitsAdjustedOffPeak_MDI_NM) ;

				System.out.println(" int_UnitsAdjustedPeak_KWH_NM ******______ "+int_UnitsAdjustedPeak_KWH_NM) ;
				System.out.println(" int_UnitsAdjustedPeak_KVARH_NM ******______ "+int_UnitsAdjustedPeak_KVARH_NM) ;
				System.out.println("  int_UnitsAdjustedPeak_MDI_NM ******______ "+int_UnitsAdjustedPeak_MDI_NM) ;


				System.out.println("int_UnitsAdjustedOffPeak_KWH  befor   "+int_UnitsToBeCharged_OffPeak_KWH);
				System.out.println("int_UnitsAdjustedPeak_KWH  befor    "+int_UnitsToBeCharged_Peak_KWH);

				System.out.println(" CTA ID with 1 IS  ..........   "+int_cta_id_Ref) ;


				int_UnitsToBeCharged_OffPeak_KWH_1 =  int_UnitsToBeCharged_OffPeak_KWH ;
				int_UnitsToBeCharged_OffPeak_KVARH_1 =  int_UnitsToBeCharged_OffPeak_KVARH  ;
				int_UnitsToBeCharged_OffPeak_MDI_1 = int_UnitsToBeCharged_OffPeak_MDI ;
				int_UnitsToBeCharged_Peak_KWH_1 =  int_UnitsToBeCharged_Peak_KWH ;
				int_UnitsToBeCharged_Peak_KVARH_1 = int_UnitsToBeCharged_Peak_KVARH ;
				int_UnitsToBeCharged_Peak_MDI_1 =  int_UnitsToBeCharged_Peak_MDI ;




				if (int_UnitsToBeCharged_OffPeak_KWH < 0 && int_UnitsAdjustedOffPeak_KWH_NM < 0){
					int_UnitsToBeCharged_OffPeak_KWH = int_UnitsToBeCharged_OffPeak_KWH -   Math.max(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM) ;

				}
				if( int_UnitsToBeCharged_OffPeak_KVARH  < 0 &&   int_UnitsAdjustedOffPeak_KVARH_NM < 0 ){

					int_UnitsToBeCharged_OffPeak_KVARH = int_UnitsToBeCharged_OffPeak_KVARH -   Math.max(int_UnitsToBeCharged_OffPeak_KVARH, int_UnitsAdjustedOffPeak_KVARH_NM);

				}
				if(int_UnitsToBeCharged_OffPeak_MDI < 0 && int_UnitsAdjustedOffPeak_MDI_NM < 0  ){

					int_UnitsToBeCharged_OffPeak_MDI = int_UnitsToBeCharged_OffPeak_MDI -  Math.max(int_UnitsToBeCharged_OffPeak_MDI ,int_UnitsAdjustedOffPeak_MDI_NM);

				}

				//				  -------- for peak 
				if ( int_UnitsToBeCharged_Peak_KWH < 0 && int_UnitsAdjustedPeak_KWH_NM <0 ){
					int_UnitsToBeCharged_Peak_KWH = int_UnitsToBeCharged_Peak_KWH - Math.max(int_UnitsToBeCharged_Peak_KWH, int_UnitsAdjustedPeak_KWH_NM);

				}
				if(int_UnitsToBeCharged_Peak_KVARH < 0 && int_UnitsAdjustedPeak_KVARH_NM < 0 ){
					int_UnitsToBeCharged_Peak_KVARH = int_UnitsToBeCharged_Peak_KVARH -  Math.max(int_UnitsToBeCharged_Peak_KVARH, int_UnitsAdjustedPeak_KVARH_NM) ;

				}
				
				System.out.println("int_UnitsToBeCharged_Peak_MDI  3  ()()()()  "+int_UnitsToBeCharged_Peak_MDI);
				System.out.println("int_UnitsToBeCharged_Peak_MDI  3  ()()()()  "+int_UnitsAdjustedPeak_MDI_NM);
				
				if(int_UnitsToBeCharged_Peak_MDI < 0 && int_UnitsAdjustedPeak_MDI_NM < 0 ) {
					int_UnitsToBeCharged_Peak_MDI = int_UnitsToBeCharged_Peak_MDI - Math.max(int_UnitsToBeCharged_Peak_MDI, int_UnitsAdjustedPeak_MDI_NM);

				}

				// In case of debt 


				if (int_UnitsToBeCharged_OffPeak_KWH  >0 && int_UnitsAdjustedOffPeak_KWH_NM  >0){
					int_UnitsToBeCharged_OffPeak_KWH = int_UnitsToBeCharged_OffPeak_KWH -   Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM) ;

				}
				if( int_UnitsToBeCharged_OffPeak_KVARH   >0 &&   int_UnitsAdjustedOffPeak_KVARH_NM  >0 ){

					int_UnitsToBeCharged_OffPeak_KVARH = int_UnitsToBeCharged_OffPeak_KVARH -   Math.min(int_UnitsToBeCharged_OffPeak_KVARH, int_UnitsAdjustedOffPeak_KVARH_NM);

				}
				if(int_UnitsToBeCharged_OffPeak_MDI  >0 && int_UnitsAdjustedOffPeak_MDI_NM  >0  ){

					int_UnitsToBeCharged_OffPeak_MDI = int_UnitsToBeCharged_OffPeak_MDI -  Math.min(int_UnitsToBeCharged_OffPeak_MDI ,int_UnitsAdjustedOffPeak_MDI_NM);

				}

				//				  -------- for peak 
				if ( int_UnitsToBeCharged_Peak_KWH  >0 && int_UnitsAdjustedPeak_KWH_NM  > 0 ){
					int_UnitsToBeCharged_Peak_KWH = int_UnitsToBeCharged_Peak_KWH - Math.min(int_UnitsToBeCharged_Peak_KWH, int_UnitsAdjustedPeak_KWH_NM);

				}
				if(int_UnitsToBeCharged_Peak_KVARH  >0 && int_UnitsAdjustedPeak_KVARH_NM  >0 ){
					int_UnitsToBeCharged_Peak_KVARH = int_UnitsToBeCharged_Peak_KVARH -  Math.min(int_UnitsToBeCharged_Peak_KVARH, int_UnitsAdjustedPeak_KVARH_NM) ;

				}
				
				System.out.println("int_UnitsToBeCharged_Peak_MDI  1  ()()()()  "+int_UnitsToBeCharged_Peak_MDI);
				if(int_UnitsToBeCharged_Peak_MDI  >0 && int_UnitsAdjustedPeak_MDI_NM  >0 ) {
					int_UnitsToBeCharged_Peak_MDI = int_UnitsToBeCharged_Peak_MDI - Math.min(int_UnitsToBeCharged_Peak_MDI, int_UnitsAdjustedPeak_MDI_NM);

				}



				System.out.println("int_UnitsAdjustedOffPeak_KWH  after   "+int_UnitsToBeCharged_OffPeak_KWH);
				System.out.println("int_UnitsAdjustedPeak_KWH  after    "+int_UnitsToBeCharged_Peak_KWH);
				
				System.out.println("int_UnitsAdjustedPeak_MDI_NM ()()()()   "+int_UnitsAdjustedPeak_MDI_NM);
				System.out.println("int_UnitsToBeCharged_Peak_MDI  2  ()()()()  "+int_UnitsToBeCharged_Peak_MDI);

				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
						" "+p_custID+","+int_BillCycID+", "+
						" "+int_UnitsToBeCharged_OffPeak_KWH+","+int_UnitsToBeCharged_OffPeak_KVARH+","+int_UnitsToBeCharged_OffPeak_MDI+", "+
						" "+int_UnitsToBeCharged_Peak_KWH+","+int_UnitsToBeCharged_Peak_KVARH+","+int_UnitsToBeCharged_Peak_MDI+", "+
						" 0,0,0, "+
                       " "+int_voltPhaseWire+",1,0,0,"+ cust_is_etax_exmt+","+meterRent+"," +
                       		""+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1," +
                       				"'"+str_CATEGORY_LIST+"' ," +
                       				"  0,0,0 , "+unitsAdjusted +" ))";
				
				
				
//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
//						" "+p_custID+","+int_BillCycID+", "+
//						" "+int_UnitsToBeCharged_OffPeak_KWH+","+int_UnitsToBeCharged_OffPeak_KVARH+","+int_UnitsToBeCharged_OffPeak_MDI+", "+
//						" "+int_UnitsToBeCharged_Peak_KWH+","+int_UnitsToBeCharged_Peak_KVARH+","+int_UnitsToBeCharged_Peak_MDI+", "+
//						" 0,0,0, "+
//						" "+int_voltPhaseWire+",1,0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"'  ))";


				//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
				//						" "+p_custID+","+int_BillCycID+", "+
				//						" "+int_UnitsToBeCharged_OffPeak_KWH+","+int_UnitsToBeCharged_OffPeak_KVARH+","+int_UnitsToBeCharged_OffPeak_MDI+", "+
				//						" "+int_UnitsToBeCharged_Peak_KWH+","+int_UnitsToBeCharged_Peak_KVARH+","+int_UnitsToBeCharged_Peak_MDI+", "+
				//						" "+int_UnitsAdjustedOffPeak_KWH_NM+","+int_UnitsAdjustedOffPeak_KVARH_NM+","+int_UnitsAdjustedOffPeak_MDI_NM+", "+
				//						//					" 0,0,0, "+
				//						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' , " +
				//						" "+int_UnitsAdjustedPeak_KWH_NM+","+int_UnitsAdjustedPeak_KVARH_NM+","+int_UnitsAdjustedPeak_MDI_NM+" "+
				//						"))";
			}


			System.out.println("Query   :"+query);
			ResultSet rslt  =  p_obj_UserData.pbl_stc_rst_executeQuery(query);
			try
			{
				if(rslt.next())
				{	
					dbl_present_ind_rebate = rslt.getDouble("REBATE")*-1;
					System.out.println("$$$$$$$$$$$$$$   \t dbl_present_ind_rebate"+dbl_present_ind_rebate);
					dbl_ED_present = rslt.getDouble(4)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ED_present"+dbl_ED_present);
					dbl_GST_present = rslt.getDouble(6)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_GST_present"+dbl_GST_present);
					dbl_GST_Subsidy_present = rslt.getDouble(8)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_GST_Subsidy_present"+dbl_GST_Subsidy_present);
					dbl_NJS_present = rslt.getDouble(18)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_NJS_present"+dbl_NJS_present);
					dbl_VariableCharges_present = rslt.getDouble(14)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_VariableCharges_present"+dbl_VariableCharges_present);
					dbl_IncomeTax_present = rslt.getDouble(3)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_IncomeTax_present"+dbl_IncomeTax_present);

					/////////////////////////////////////////////////////////////////////////////////////////
					////BY: AHMAD SHEERAZ
					////DATED: 30-08-13
					////UPDATE: ADD EITTax Adjustment field similar to WithHolding income tax field
					/////////////////////////////////////////////////////////////////////////////////////////

					dbl_EITTax_present = rslt.getDouble(31)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_EITTax_present"+dbl_EITTax_present);

					///////////////////////////////END UPDATE////////////////////////////////////////////////
					////DATED: 16-09-13
					////UPDATE: ADD Component similar to ETax.
					///////////////////////////////END UPDATE////////////////////////////////////////////////

					dbl_FTax_present = rslt.getDouble(32)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_FTax_present"+dbl_FTax_present);

					///////////////////////////////////////////////////////////////////////////////////

					dbl_SalesTax_present = rslt.getDouble(20)*-1;
					System.out.println("$$$$$$$$$$$$$ \t dbl_SalesTax_present"+dbl_SalesTax_present);
					dbl_SeasonalCharges_present = rslt.getDouble(24)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_SeasonalCharges_present"+dbl_SeasonalCharges_present);
					dbl_AgriSubPrv_present = rslt.getDouble(16)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriSubPrv_present"+dbl_AgriSubPrv_present);
					dbl_AgriSubFed_present = rslt.getDouble(27)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriSubFed_present"+dbl_AgriSubFed_present);
					dbl_AgriTODRelief_present = rslt.getDouble(26)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgriTODRelief_present"+dbl_AgriTODRelief_present);
					dbl_EQSur_present = rslt.getDouble(29)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_EQSur_present"+dbl_EQSur_present);
					dbl_ITSur_present = rslt.getDouble(30)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ITSur_present"+dbl_ITSur_present);
					dbl_FixedCharges_present = rslt.getDouble(10)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_FixedCharges_present"+dbl_FixedCharges_present);
					dbl_LPF_present  = rslt.getDouble(11)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_LPF_present"+dbl_LPF_present );
					dbl_MeterRent_present  = rslt.getDouble(1)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_MeterRent_present "+dbl_MeterRent_present );
					dbl_ServiceRent_present  = rslt.getDouble(2)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ServiceRent_present "+dbl_ServiceRent_present );
					dbl_LPSurcharge_present  = rslt.getDouble(9)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_LPSurcharge_present "+dbl_LPSurcharge_present );
					//..................................................... by AQ................................
					dbl_adv_it_present  = rslt.getDouble(38)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_adv_it_present "+dbl_adv_it_present );	
					dbl_st_retailer_present  = rslt.getDouble(39)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_st_retailer_present "+dbl_st_retailer_present );
					dbl_it_stealmelters_present  = rslt.getDouble(40)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_it_stealmelters_present "+dbl_it_stealmelters_present );

					dbl_dssur_present  = rslt.getDouble(33)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_dssur_present "+dbl_dssur_present );
					dbl_uofsur_present  = rslt.getDouble(35)*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_uofsur_present "+dbl_uofsur_present );	

					// new components 7 2 2015

					dbl_fcsur_present  = rslt.getDouble("FCSUR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_fcsur_present "+dbl_fcsur_present );
					dbl_trsur_present  = rslt.getDouble("TRSUR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_trsur_present "+dbl_trsur_present );	

					//.....................................................end here by AQ................................	

					// PVT_AGR_GST_SBDY , PVT_AGR_FIX_SBDY , PVT_AGR_TRF_SBDY

					dbl_AgrTariffSub_present = rslt.getDouble("PVT_AGR_TRF_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrTariffSub_present "+dbl_AgrTariffSub_present );
					dbl_AgrFixSub_present   = rslt.getDouble("PVT_AGR_FIX_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrFixSub_present "+dbl_AgrFixSub_present );
					dbl_AgrGSTSub_present  = rslt.getDouble("PVT_AGR_GST_SBDY")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AgrGSTSub_present "+dbl_AgrGSTSub_present );
					// addational sale tax  by Najib 2019-02-20
					dbl_additional_sal_tax_present =  rslt.getDouble("ASTAX_CHRG")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_additional_sal_tax_present "+dbl_additional_sal_tax_present );	

					dbl_ZRIR_VAR_present =  rslt.getDouble("ZRIR_VAR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_VAR_present "+dbl_ZRIR_VAR_present );

					dbl_ZRIR_FIX_present =  rslt.getDouble("ZRIR_FIX")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_VAR_present "+dbl_ZRIR_FIX_present );

					dbl_ZRIR_SEASIONAL_present =  rslt.getDouble("ZRIR_SEASONAL")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_SEASIONAL_present "+dbl_ZRIR_SEASIONAL_present );

					dbl_ZRIR_NJS_present  =  rslt.getDouble("ZRIR_NJS")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_SEASIONAL_present "+dbl_ZRIR_NJS_present  );

					dbl_ZRIR_FC_present  =  rslt.getDouble("ZRIR_FC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_SEASIONAL_present "+dbl_ZRIR_FC_present );
					
					// 2020-05-07
					
					dbl_ZRIR_AQTA1_present  =  rslt.getDouble("ZRIR_AQTA1")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA1_present "+dbl_ZRIR_AQTA1_present );
					
					dbl_ZRIR_AQTA2_present  =  rslt.getDouble("ZRIR_AQTA2")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA2_present "+dbl_ZRIR_AQTA2_present );
					
					dbl_ZRIR_AQTA3_present  =  rslt.getDouble("ZRIR_AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA3_present "+dbl_ZRIR_AQTA3_present );
					
					// ---------------- 					
					dbl_ISP2_TARIFF_DIFF_present  =  rslt.getDouble("ISP2_TARIFF_DIFF")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_TARIFF_DIFF_present "+dbl_ISP2_TARIFF_DIFF_present );
					
					dbl_PMREL22_present  =  rslt.getDouble("PMREL22")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_PMREL22_present "+dbl_PMREL22_present );
					
					dbl_WDI25_VAR_present  =  rslt.getDouble("WDI25_VAR")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_VAR_present "+dbl_WDI25_VAR_present );
					
					
					dbl_WE_USPS_KWH_UNIT1_present   = rslt.getDouble("WE_USPS_KWH_UNIT1");
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WE_USPS_KWH_UNIT1_present   "+dbl_WE_USPS_KWH_UNIT1_present   );
					
					dbl_WE_USPS_KWH_UNIT2_present   = rslt.getDouble("WE_USPS_KWH_UNIT2");
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WE_USPS_KWH_UNIT2_present   "+dbl_WE_USPS_KWH_UNIT2_present   );
					
					
					
					dbl_WDI25_FCSUR_present  =  rslt.getDouble("WDI25_FC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_FCSUR_present "+dbl_WDI25_FCSUR_present );
					
					dbl_WDI25_AQTA_present  =  rslt.getDouble("WDI25_AQTA")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_WDI25_AQTA_present "+dbl_WDI25_AQTA_present );
					
					dbl_ISP2_RELIEF_present  =  rslt.getDouble("ISP2_RELIEF")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_RELIEF_present "+dbl_ISP2_RELIEF_present );
					
					dbl_UMPL_VAR_present  =  rslt.getDouble("USPS")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_VAR_present "+dbl_UMPL_VAR_present );
					
					dbl_UMPL_AQTA_present  =  rslt.getDouble("UMPL_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_AQTA_present "+dbl_UMPL_AQTA_present );
					
					dbl_UMPL_AQTA7_present  =  rslt.getDouble("UMPL_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_UMPL_AQTA7_present "+dbl_UMPL_AQTA7_present );
					
					dbl_ISP2_DISCOUNT_present  =  rslt.getDouble("ISP2_DISCOUNT")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_DISCOUNT_present "+dbl_ISP2_DISCOUNT_present );
					
					dbl_ISP2_AQTA3_present  =  rslt.getDouble("ISP2_AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA3_present "+dbl_ISP2_AQTA3_present );
					
					dbl_ISP2_AQTA4_present  =  rslt.getDouble("ISP2_AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA4_present "+dbl_ISP2_AQTA4_present );
					
					dbl_ISP2_AQTA5_present  =  rslt.getDouble("ISP2_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA5_present "+dbl_ISP2_AQTA5_present );
					
					dbl_ISP2_AQTA7_present  =  rslt.getDouble("ISP2_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ISP2_AQTA7_present "+dbl_ISP2_AQTA7_present );
					
					//----------------- end 
					
					dbl_ZRIR_AQTA4_present  =  rslt.getDouble("ZRIR_AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA4_present "+dbl_ZRIR_AQTA4_present );
					
					dbl_ZRIR_AQTA5_present  =  rslt.getDouble("ZRIR_AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA5_present "+dbl_ZRIR_AQTA5_present );
					
					dbl_ZRIR_AQTA7_present  =  rslt.getDouble("ZRIR_AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_AQTA7_present "+dbl_ZRIR_AQTA7_present );
					
					dbl_ZRIR_ADMC_present  =  rslt.getDouble("ZRIR_ADMC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ZRIR_ADMC_present "+dbl_ZRIR_ADMC_present );
					
                    //2020-05-07
					dbl_AQTA_present  =  rslt.getDouble("AQTA")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA_present "+dbl_AQTA_present );
					
					dbl_AQTA2_present  =  rslt.getDouble("AQTA2")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA2_present "+dbl_AQTA2_present );
					
					dbl_AQTA3_present  =  rslt.getDouble("AQTA3")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA3_present "+dbl_AQTA3_present );
					
					dbl_AQTA4_present  =  rslt.getDouble("AQTA4")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA4_present "+dbl_AQTA4_present );
					
					dbl_AQTA5_present  =  rslt.getDouble("AQTA5")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA5_present "+dbl_AQTA5_present );
					
					dbl_AQTA7_present  =  rslt.getDouble("AQTA7")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_AQTA7_present "+dbl_AQTA7_present );
					
					dbl_ADMC_present  =  rslt.getDouble("ADMC")*-1;
					System.out.println("$$$$$$$$$$$$$$ \t dbl_ADMC_present "+dbl_ADMC_present );
				}
			}catch(Exception e){e.printStackTrace();}


			/// net metering case with set 3 and 4  2019-08-21

			if(int_cta_id_Ref==1 && ( int_UnitsAdjustedOffPeak_KWH_NM !=0 ||  int_UnitsAdjustedOffPeak_KVARH_NM !=0  || int_UnitsAdjustedOffPeak_MDI_NM !=0
					||int_UnitsAdjustedPeak_KWH_NM!=0 || int_UnitsAdjustedPeak_KVARH_NM != 0 || int_UnitsAdjustedPeak_MDI_NM != 0

					) ){

				System.out.println(" CTA cases have been started here ........ ") ;
				System.out.println("int_UnitsAdjustedOffPeak_KWH_NM  befor 22  "+int_UnitsAdjustedOffPeak_KWH_NM);
				System.out.println("int_UnitsToBeCharged_OffPeak_KWH_1  befor 22  "+int_UnitsToBeCharged_OffPeak_KWH_1);
				System.out.println("int_UnitsAdjustedPeak_KWH_NM  befor22    "+int_UnitsAdjustedPeak_KWH_NM);

				System.out.println("int_UnitsAdjustedOffPeak_KWH befor 22  "+int_UnitsAdjustedOffPeak_KWH);
				System.out.println("int_UnitsAdjustedPeak_KWH befor  22   "+int_UnitsAdjustedPeak_KWH);


				if (int_UnitsToBeCharged_OffPeak_KWH_1 < 0 && int_UnitsAdjustedOffPeak_KWH_NM < 0){

					int_UnitsAdjustedOffPeak_KWH_NM  = int_UnitsAdjustedOffPeak_KWH_NM -    Math.max(int_UnitsToBeCharged_OffPeak_KWH_1, int_UnitsAdjustedOffPeak_KWH_NM) ;
				}
				if( int_UnitsToBeCharged_OffPeak_KVARH_1  < 0 &&   int_UnitsAdjustedOffPeak_KVARH_NM < 0 ){


					int_UnitsAdjustedOffPeak_KVARH_NM = int_UnitsAdjustedOffPeak_KVARH_NM -    Math.max(int_UnitsToBeCharged_OffPeak_KVARH_1, int_UnitsAdjustedOffPeak_KVARH_NM);
				}
				if(int_UnitsToBeCharged_OffPeak_MDI_1 < 0 && int_UnitsAdjustedOffPeak_MDI_NM < 0  ){


					int_UnitsAdjustedOffPeak_MDI_NM =  int_UnitsAdjustedOffPeak_MDI_NM -   Math.max(int_UnitsToBeCharged_OffPeak_MDI_1 ,int_UnitsAdjustedOffPeak_MDI_NM);
				}

				//				  -------- for peak 
				if ( int_UnitsToBeCharged_Peak_KWH_1 < 0 && int_UnitsAdjustedPeak_KWH_NM <0 ){

					int_UnitsAdjustedPeak_KWH_NM = int_UnitsAdjustedPeak_KWH_NM - Math.max(int_UnitsToBeCharged_Peak_KWH_1, int_UnitsAdjustedPeak_KWH_NM);
				}
				if(int_UnitsToBeCharged_Peak_KVARH_1 < 0 && int_UnitsAdjustedPeak_KVARH_NM < 0 ){

					int_UnitsAdjustedPeak_KVARH_NM = int_UnitsAdjustedPeak_KVARH_NM - Math.max(int_UnitsAdjustedPeak_KVARH_NM, int_UnitsToBeCharged_Peak_KVARH_1);
				}
				if(int_UnitsToBeCharged_Peak_MDI_1 < 0 && int_UnitsAdjustedPeak_MDI_NM < 0 ) {

					int_UnitsAdjustedPeak_MDI_NM = int_UnitsAdjustedPeak_MDI_NM - Math.max(int_UnitsAdjustedPeak_MDI_NM, int_UnitsToBeCharged_Peak_MDI_1);
				}

				// In case of debt 

				System.out.println(" int_UnitsToBeCharged_OffPeak_KWH_1 33333 " +int_UnitsToBeCharged_OffPeak_KWH_1) ;
				System.out.println(" int_UnitsAdjustedOffPeak_KWH_NM  44444  " +int_UnitsAdjustedOffPeak_KWH_NM) ;

				if (int_UnitsToBeCharged_OffPeak_KWH_1  > 0 && int_UnitsAdjustedOffPeak_KWH_NM  >0){
					System.out.println( " this check will work here ...... ");
					System.out.println(" int_UnitsToBeCharged_OffPeak_KWH_1 " +int_UnitsToBeCharged_OffPeak_KWH_1) ;
					System.out.println(" int_UnitsAdjustedOffPeak_KWH_NM " +int_UnitsAdjustedOffPeak_KWH_NM) ;

					int_UnitsAdjustedOffPeak_KWH_NM  = int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH_1, int_UnitsAdjustedOffPeak_KWH_NM) ;
					System.out.println(" 11111 int_UnitsAdjustedOffPeak_KWH_NM  =  int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)  "+ ( int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)) );
				}
				if( int_UnitsToBeCharged_OffPeak_KVARH_1   > 0 &&   int_UnitsAdjustedOffPeak_KVARH_NM  >0 ){


					int_UnitsAdjustedOffPeak_KVARH_NM = int_UnitsAdjustedOffPeak_KVARH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KVARH_1, int_UnitsAdjustedOffPeak_KVARH_NM);
				}
				if(int_UnitsToBeCharged_OffPeak_MDI_1  >0 && int_UnitsAdjustedOffPeak_MDI_NM  >0  ){


					int_UnitsAdjustedOffPeak_MDI_NM =  int_UnitsAdjustedOffPeak_MDI_NM -   Math.min(int_UnitsToBeCharged_OffPeak_MDI_1 ,int_UnitsAdjustedOffPeak_MDI_NM);
				}

				//				  -------- for peak 


				System.out.println("   2222222  int_UnitsAdjustedOffPeak_KWH_NM  =  int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)  "+ ( int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)) );
				if ( int_UnitsToBeCharged_Peak_KWH  >0 && int_UnitsAdjustedPeak_KWH_NM  > 0 ){

					int_UnitsAdjustedPeak_KWH_NM = int_UnitsAdjustedPeak_KWH_NM - Math.min(int_UnitsToBeCharged_Peak_KWH, int_UnitsAdjustedPeak_KWH_NM);
					System.out.println("int_UnitsAdjustedOffPeak_KWH_NM  =  int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)  "+ ( int_UnitsAdjustedOffPeak_KWH_NM -    Math.min(int_UnitsToBeCharged_OffPeak_KWH, int_UnitsAdjustedOffPeak_KWH_NM)) );
				}
				if(int_UnitsToBeCharged_Peak_KVARH  >0 && int_UnitsAdjustedPeak_KVARH_NM  >0 ){

					int_UnitsAdjustedPeak_KVARH_NM = int_UnitsAdjustedPeak_KVARH_NM - Math.min(int_UnitsAdjustedPeak_KVARH_NM, int_UnitsToBeCharged_Peak_KVARH);
				}
				if(int_UnitsToBeCharged_Peak_MDI  >0 && int_UnitsAdjustedPeak_MDI_NM  >0 ) {

					int_UnitsAdjustedPeak_MDI_NM = int_UnitsAdjustedPeak_MDI_NM - Math.min(int_UnitsAdjustedPeak_MDI_NM, int_UnitsToBeCharged_Peak_MDI);
				}



				System.out.println("int_UnitsAdjustedOffPeak_KWH_NM  After22   "+int_UnitsAdjustedOffPeak_KWH_NM);
				System.out.println("int_UnitsAdjustedPeak_KWH_NM  After22    "+int_UnitsAdjustedPeak_KWH_NM);





				//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
				//				" "+p_custID+","+int_BillCycID+", "+
				//				" 0,0,0, "+
				//				" 0,0,0, "+
				//				" "+int_UnitsAdjustedOffPeak_KWH_NM+","+int_UnitsAdjustedOffPeak_KVARH_NM+","+int_UnitsAdjustedOffPeak_MDI_NM+", "+
				//				//					" 0,0,0, "+
				//				" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' , " +
				//				" "+int_UnitsAdjustedPeak_KWH_NM+","+int_UnitsAdjustedPeak_KVARH_NM+","+int_UnitsAdjustedPeak_MDI_NM+" "+
				//				"))";

				// change according to the instraction of javed saab that  set 3 and set 4 should add becouse rate of both is equal 

				int kwhset = int_UnitsAdjustedOffPeak_KWH_NM +  int_UnitsAdjustedPeak_KWH_NM ;
				int kvarhset  =  int_UnitsAdjustedOffPeak_KVARH_NM  +  int_UnitsAdjustedPeak_KVARH_NM ;
				int mdi_set =  int_UnitsAdjustedOffPeak_MDI_NM  +  int_UnitsAdjustedPeak_MDI_NM ;
				
				
				
				
				

				
				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
						" "+p_custID+","+int_BillCycID+", "+
						" 0,0,0, "+
						" 0,0,0, "+
						" 0,0,0, "+
						" "+int_voltPhaseWire+","+int_No_of_Months+",0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+"," +
						" "+seasonalCharges+",1," +
				        "'"+str_CATEGORY_LIST+"' , " +
						" "+kwhset+","+kvarhset+","+mdi_set+" , "+unitsAdjusted +" "+
						"))";
				
				
				
//				query = "SELECT * FROM TABLE(FNC_GET_SEGREGATED_BILL( "+
//						" "+p_custID+","+int_BillCycID+", "+
//						" 0,0,0, "+
//						" 0,0,0, "+
//						" 0,0,0, "+
//						//							" "+int_UnitsAdjustedOffPeak_KWH_NM+","+int_UnitsAdjustedOffPeak_KVARH_NM+","+int_UnitsAdjustedOffPeak_MDI_NM+", "+
//						//					" 0,0,0, "+
//						" "+int_voltPhaseWire+",1,0,0,"+ cust_is_etax_exmt+","+meterRent+","+serviceRent+","+FixedCahrges+","+LPF+","+seasonalCharges+",1,'"+str_CATEGORY_LIST+"' , " +
//						" "+kwhset+","+kvarhset+","+mdi_set+" "+
//						"))";

                   

				System.out.println("Query   333333333333  :"+query);
				ResultSet rslt_nm  =  p_obj_UserData.pbl_stc_rst_executeQuery(query);
				try
				{
					if(rslt_nm.next())
					{	

						dbl_VariableCharges_present_nm = rslt_nm.getDouble(14)*-1;
						System.out.println("$$$$$$$$$$$$$$ \t dbl_VariableCharges_present_nm  "+dbl_VariableCharges_present_nm);

						if((int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM) >0  && dbl_VariableCharges_present_nm  < 0  ){
							System.out.println("(int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM)  1 = "+(int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM));
							dbl_VariableCharges_present_nm = -1*dbl_VariableCharges_present_nm ;
							System.out.println(" dbl_VariableCharges_present_nm  1 " +dbl_VariableCharges_present_nm) ;
						}
						if((int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM) < 0  && dbl_VariableCharges_present_nm > 0  ){

							System.out.println("(int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM) 2 = "+(int_UnitsAdjustedOffPeak_KWH_NM+int_UnitsAdjustedPeak_KWH_NM));
							dbl_VariableCharges_present_nm = -1*dbl_VariableCharges_present_nm ;
							System.out.println("  dbl_VariableCharges_present_nm  2 " +dbl_VariableCharges_present_nm) ;
						}

					}
				}catch(Exception e){e.printStackTrace();}







			}
			/// net metering case with set 3 and 4 end here 2019-08-21

			// Queries to get components for 2 years tariff rates


			dbl_VariableCharges_present = dbl_VariableCharges_present+dbl_VariableCharges_present_nm ;  // case for net metering 2019-08-21


			dbl_ind_rebate = dbl_previous_ind_rebate - dbl_present_ind_rebate;
			dbl_ind_rebate_total =dbl_ind_rebate_total+ dbl_ind_rebate;
			dbl_ED = dbl_ED_previous - dbl_ED_present;
			
			dbl_ED_total =dbl_ED_total+ dbl_ED;
			dbl_GST = dbl_GST_previous - dbl_GST_present;
			dbl_GST_total =dbl_GST_total+  dbl_GST ;
			dbl_GST_Subsidy = dbl_GST_Subsidy_previous - dbl_GST_Subsidy_present;
			dbl_GST_Subsidy_total = dbl_GST_Subsidy_total+  dbl_GST_Subsidy;
			dbl_NJS = dbl_NJS_previous - dbl_NJS_present;
			dbl_NJS_total = dbl_NJS_total+  dbl_NJS;
			dbl_VariableCharges = dbl_VariableCharges_previous - dbl_VariableCharges_present;			
			
			
//			dbl_VariableCharges_total = dbl_VariableCharges_total+ dbl_VariableCharges;
			dbl_IncomeTax = dbl_IncomeTax_previous - dbl_IncomeTax_present;
			dbl_IncomeTax_total = dbl_IncomeTax_total+ dbl_IncomeTax;
			/////////////////////////////////////////////////////////////////////////////////////////
			////BY: AHMAD SHEERAZ
			////DATED: 10-07-13
			////UPDATE: ADD EITTax Adjustment field similar to WithHolding income tax field
			/////////////////////////////////////////////////////////////////////////////////////////

			dbl_EITTax = dbl_EITTax_previous - dbl_EITTax_present;
			dbl_EITTax_total = dbl_EITTax_total+ dbl_EITTax;

			////DATED: 16-09-13
			////UPDATE: ADD Component similar to ETax.
			///////////////////////////////END UPDATE////////////////////////////////////////////////

			dbl_FTax = dbl_FTax_previous - dbl_FTax_present;
			dbl_FTax_total = dbl_FTax_total+ dbl_FTax ;
			///////////////////////////////////////////////////////////////////////////////////

			dbl_SalesTax = dbl_SalesTax_previous - dbl_SalesTax_present;
			dbl_SalesTax_total =dbl_SalesTax_total+  dbl_SalesTax ;
			dbl_SeasonalCharges = dbl_SeasonalCharges_previous - dbl_SeasonalCharges_present;
			dbl_SeasonalCharges_total =  dbl_SeasonalCharges_total+ dbl_SeasonalCharges ;
			
			dbl_AgriSubPrv = dbl_AgriSubPrv_previous - dbl_AgriSubPrv_present;
			dbl_AgriSubPrv_total =dbl_AgriSubPrv_total+   dbl_AgriSubPrv ;
			dbl_AgriSubFed = dbl_AgriSubFed_previous - dbl_AgriSubFed_present;
			dbl_AgriSubFed_total = dbl_AgriSubFed_total+dbl_AgriSubFed ;
			dbl_AgriTODRelief = dbl_AgriTODRelief_previous - dbl_AgriTODRelief_present;
			dbl_AgriTODRelief_total = dbl_AgriTODRelief_total+dbl_AgriTODRelief;
			dbl_EQSur = dbl_EQSur_previous - dbl_EQSur_present;
			dbl_EQSur_total =dbl_EQSur_total+ dbl_EQSur ;
			//			dbl_ITSur = dbl_ITSur_previous - dbl_ITSur_present;
			dbl_FixedCharges = dbl_FixedCharges_previous - dbl_FixedCharges_present;
			dbl_FixedCharges_total = dbl_FixedCharges_total+ dbl_FixedCharges ;
			
			System.out.println("dbl_FixedCharges is "+dbl_FixedCharges) ;
			System.out.println("dbl_FixedCharges_total is "+dbl_FixedCharges_total) ;
			
//			this fileds will go as it as 
			dbl_LPF = dbl_LPF_previous - dbl_LPF_present;
			
			dbl_LPF = 0 ;      //  end epf penalty  date 2024-11-25 by order of javed saab . Amir miraz need to give us decisions letter.
			
			dbl_LPF_total = dbl_LPF_total+ dbl_LPF ;
			
			dbl_LPF_total = 0 ; //  end epf penalty  date 2024-11-25 by order of javed saab . Amir miraz need to give us decisions letter.

			dbl_MeterRent = dbl_MeterRent_previous - dbl_MeterRent_present;
//			dbl_MeterRent_total = dbl_MeterRent ;
			dbl_ServiceRent = dbl_ServiceRent_previous - dbl_ServiceRent_present;
			//dbl_LPSurcharge = dbl_LPSurcharge_previous - dbl_LPSurcharge_present;
			//.......................... by AQ.......................
			dbl_adv_it = dbl_adv_it_previous - dbl_adv_it_present ;
			dbl_adv_it_total  = dbl_adv_it_total+ dbl_adv_it ;
			dbl_st_retailer = dbl_st_retailer_previous - dbl_st_retailer_present;
			dbl_st_retailer_total = dbl_st_retailer_total+ dbl_st_retailer;

			dbl_it_stealmelters = dbl_it_stealmelters_previous - dbl_it_stealmelters_present ;
			dbl_it_stealmelters_total = dbl_it_stealmelters_total+dbl_it_stealmelters ;

			dbl_dssur   = dbl_dssur_previous - dbl_dssur_present ;
			dbl_dssur_total = dbl_dssur_total+ dbl_dssur ;
			dbl_uofsur  = dbl_uofsur_previous - dbl_uofsur_present;
			dbl_uofsur_total = dbl_uofsur_total+ dbl_uofsur ;

			dbl_fcsur   = dbl_fcsur_previous - dbl_fcsur_present ;
			
			dbl_trsur   = dbl_trsur_previous - dbl_trsur_present;
			dbl_trsur_total = dbl_trsur_total+ dbl_trsur ;


			dbl_AgrTariffSub = dbl_AgrTariffSub_previous - dbl_AgrTariffSub_present ;
			dbl_AgrTariffSub_total = dbl_AgrTariffSub_total+dbl_AgrTariffSub;
			dbl_AgrFixSub    = dbl_AgrFixSub_previous    - dbl_AgrFixSub_present ;
			dbl_AgrFixSub_total = dbl_AgrFixSub_total+dbl_AgrFixSub ;
			dbl_AgrGSTSub    = dbl_AgrGSTSub_previous    - dbl_AgrGSTSub_present ;
			dbl_AgrGSTSub_total =dbl_AgrGSTSub_total+ dbl_AgrGSTSub ;
			//......................... end here by AQ..............

			// addational sale tax 
			dbl_additional_sal_tax = dbl_additional_sal_tax_previous-dbl_additional_sal_tax_present;
			dbl_additional_sal_tax_total =dbl_additional_sal_tax_total+ dbl_additional_sal_tax ;

			dbl_ZRIR_VAR = dbl_ZRIR_VAR_previous-dbl_ZRIR_VAR_present ;
			dbl_ZRIR_VAR_total =dbl_ZRIR_VAR_total+ dbl_ZRIR_VAR ;

			dbl_ZRIR_FIX = dbl_ZRIR_FIX_previous-dbl_ZRIR_FIX_present ;
			dbl_ZRIR_FIX_total =dbl_ZRIR_FIX_total+ dbl_ZRIR_FIX ;

			dbl_ZRIR_NJS = dbl_ZRIR_NJS_previous-dbl_ZRIR_NJS_present ;
			dbl_ZRIR_NJS_total = dbl_ZRIR_NJS_total+dbl_ZRIR_NJS ;
			dbl_ZRIR_SEASIONAL = dbl_ZRIR_SEASIONAL_previous-dbl_ZRIR_SEASIONAL_present;
			dbl_ZRIR_SEASIONAL_total = dbl_ZRIR_SEASIONAL_total+ dbl_ZRIR_SEASIONAL ;
			dbl_ZRIR_FC= dbl_ZRIR_FC_previous-dbl_ZRIR_FC_present ;
			dbl_ZRIR_FC_total = dbl_ZRIR_FC_total+dbl_ZRIR_FC ;
			// 2020-05-07
			dbl_ZRIR_AQTA1= dbl_ZRIR_AQTA1_previous-dbl_ZRIR_AQTA1_present ;
			dbl_ZRIR_AQTA1_total = dbl_ZRIR_AQTA1_total+ dbl_ZRIR_AQTA1;
			dbl_ZRIR_AQTA2= dbl_ZRIR_AQTA2_previous-dbl_ZRIR_AQTA2_present ;
			dbl_ZRIR_AQTA2_total = dbl_ZRIR_AQTA2_total+ dbl_ZRIR_AQTA2 ;
			dbl_ZRIR_AQTA3= dbl_ZRIR_AQTA3_previous-dbl_ZRIR_AQTA3_present ;
			dbl_ZRIR_AQTA3_total = dbl_ZRIR_AQTA3_total+ dbl_ZRIR_AQTA3 ;
			//---- new from 
			dbl_ISP2_TARIFF_DIFF= dbl_ISP2_TARIFF_DIFF_previous - dbl_ISP2_TARIFF_DIFF_present ;
			dbl_ISP2_TARIFF_DIFF_total =dbl_ISP2_TARIFF_DIFF_total+ dbl_ISP2_TARIFF_DIFF ;
			dbl_PMREL22_DIFF= dbl_PMREL22_previous - dbl_PMREL22_present ;
			dbl_PMREL22_DIFF_total = dbl_PMREL22_DIFF_total+ dbl_PMREL22_DIFF;
			
			dbl_WDI25_VAR= dbl_WDI25_VAR_previous - dbl_WDI25_VAR_present ;
			dbl_WDI25_VAR_total = dbl_WDI25_VAR_total+dbl_WDI25_VAR ;
			
			System.out.println("dbl_WE_USPS_KWH_UNIT1_previous is "+dbl_WE_USPS_KWH_UNIT1_previous);
			System.out.println("dbl_WE_USPS_KWH_UNIT1_present is "+dbl_WE_USPS_KWH_UNIT1_present);
			dbl_WE_USPS_KWH_UNIT1= dbl_WE_USPS_KWH_UNIT1_previous - dbl_WE_USPS_KWH_UNIT1_present ;
			System.out.println("dbl_WE_USPS_KWH_UNIT1 is "+dbl_WE_USPS_KWH_UNIT1);
			
			
			System.out.println("dbl_WE_USPS_KWH_UNIT2_previous is "+dbl_WE_USPS_KWH_UNIT2_previous);
			System.out.println("dbl_WE_USPS_KWH_UNIT2_present is "+dbl_WE_USPS_KWH_UNIT2_present);
			dbl_WE_USPS_KWH_UNIT2= dbl_WE_USPS_KWH_UNIT2_previous - dbl_WE_USPS_KWH_UNIT2_present ;
			
			System.out.println("dbl_WE_USPS_KWH_UNIT2 is "+dbl_WE_USPS_KWH_UNIT2);
			
			
			
			dbl_WDI25_FCSUR= dbl_WDI25_FCSUR_previous - dbl_WDI25_FCSUR_present ;
			dbl_WDI25_FCSUR_total = dbl_WDI25_FCSUR_total+dbl_WDI25_FCSUR ;
			
			dbl_WDI25_AQTA= dbl_WDI25_AQTA_previous - dbl_WDI25_AQTA_present ;
			dbl_WDI25_AQTA_total= dbl_WDI25_AQTA_total+ dbl_WDI25_AQTA ;
//			-------- new add up to

			dbl_ISP2_RELIEF= dbl_ISP2_RELIEF_previous - dbl_ISP2_RELIEF_present ;
			dbl_ISP2_RELIEF_total = dbl_ISP2_RELIEF_total+ dbl_ISP2_RELIEF ;
			
			
			dbl_UMPL_VAR= dbl_UMPL_VAR_previous - dbl_UMPL_VAR_present ;
			if ( int_tariff != 1 && int_tariff != 3 && int_tariff != 4 && int_tariff != 5 && int_tariff != 6 && int_tariff != 55 && int_tariff != 56 && int_tariff != 66 ) {     
			   dbl_UMPL_VAR = 0 ;
			}
			
			dbl_UMPL_VAR_total  = dbl_UMPL_VAR_total+ dbl_UMPL_VAR ;
			dbl_UMPL_AQTA= dbl_UMPL_AQTA_previous - dbl_UMPL_AQTA_present ;
			dbl_UMPL_AQTA_total =dbl_UMPL_AQTA_total+ dbl_UMPL_AQTA ;
			
			dbl_ISP2_DISCOUNT= dbl_ISP2_DISCOUNT_previous-dbl_ISP2_DISCOUNT_present ;
			dbl_ISP2_DISCOUNT_total = dbl_ISP2_DISCOUNT_total+ dbl_ISP2_DISCOUNT ;
			dbl_ISP2_AQTA3= dbl_ISP2_AQTA3_previous-dbl_ISP2_AQTA3_present ;
			dbl_ISP2_AQTA3_total = dbl_ISP2_AQTA3_total+ dbl_ISP2_AQTA3 ;
			dbl_ISP2_AQTA4= dbl_ISP2_AQTA4_previous-dbl_ISP2_AQTA4_present ;
			dbl_ISP2_AQTA4_total = dbl_ISP2_AQTA4_total+ dbl_ISP2_AQTA4 ;
			dbl_ISP2_AQTA5= dbl_ISP2_AQTA5_previous-dbl_ISP2_AQTA5_present ;
			dbl_ISP2_AQTA5_total = dbl_ISP2_AQTA5_total+ dbl_ISP2_AQTA5 ;
			dbl_ISP2_AQTA7= dbl_ISP2_AQTA7_previous-dbl_ISP2_AQTA7_present ;
			dbl_ISP2_AQTA7_total = dbl_ISP2_AQTA7_total+ dbl_ISP2_AQTA7 ;
						
			//---- end 
			dbl_ZRIR_AQTA4= dbl_ZRIR_AQTA4_previous-dbl_ZRIR_AQTA4_present ;
			dbl_ZRIR_AQTA4_total = dbl_ZRIR_AQTA4_total+ dbl_ZRIR_AQTA4 ;
			dbl_ZRIR_AQTA5= dbl_ZRIR_AQTA5_previous-dbl_ZRIR_AQTA5_present ;
			dbl_ZRIR_AQTA5_total = dbl_ZRIR_AQTA5_total+ dbl_ZRIR_AQTA5 ;
			dbl_ZRIR_AQTA7= dbl_ZRIR_AQTA7_previous-dbl_ZRIR_AQTA7_present ;
			dbl_ZRIR_AQTA7_total = dbl_ZRIR_AQTA7_total+dbl_ZRIR_AQTA7 ;
			dbl_ZRIR_ADMC= dbl_ZRIR_ADMC_previous-dbl_ZRIR_ADMC_present ;
			dbl_ZRIR_ADMC_total =dbl_ZRIR_ADMC_total+ dbl_ZRIR_ADMC ;
			
			// END 2020-05-07
			

			dbl_AQTA = dbl_AQTA_previous -dbl_AQTA_present  ;
			dbl_AQTA_total = dbl_AQTA_total+ dbl_AQTA ;
			
			dbl_AQTA2 = dbl_AQTA2_previous -dbl_AQTA2_present  ;
			dbl_AQTA2_total = dbl_AQTA2_total+ dbl_AQTA2 ;
			dbl_AQTA3 = dbl_AQTA3_previous -dbl_AQTA3_present  ;
//			dbl_AQTA3_total = dbl_AQTA3_total+ dbl_AQTA3 ;
			dbl_AQTA4 = dbl_AQTA4_previous -dbl_AQTA4_present  ;
//			dbl_AQTA4_total = dbl_AQTA4_total+dbl_AQTA4 ;
			dbl_AQTA5 = dbl_AQTA5_previous -dbl_AQTA5_present  ;
//			dbl_AQTA5_total = dbl_AQTA5_total+dbl_AQTA5 ;
			dbl_AQTA7 = dbl_AQTA7_previous -dbl_AQTA7_present  ;
//			dbl_AQTA7_total = dbl_AQTA7_total+ dbl_AQTA7 ;
			dbl_ADMC = dbl_ADMC_previous -dbl_ADMC_present  ;
			dbl_ADMC_total = dbl_ADMC_total+ dbl_ADMC;


			//--------------------------------
			//if (int_ConnectionType == 2 || int_ConnectionType == 3)
			//{
			p_obj_UserData.pbl_bln_addNewTable("CP_CATEGORY","select * from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "+p_recID);


			if (p_obj_UserData.pbl_bln_isNextRowAvailable("CP_CATEGORY"))
			{
				
				
				
				System.out.println("dbl_FixedCharges is 3 ****************   "+p_obj_UserData.pbl_str_getData("CP_CATEGORY","FIXED_CHARGES_ADJ")) ;
				
				System.out.println("dbl_FixedCharges is 4 ****************   "+dbl_FixedCharges) ;
				
				System.out.println("@@@@@@@@@@@@@@@===dbl_FixedCharges==="+dbl_FixedCharges);
				dbl_MeterRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","METER_RENT_ADJ"))*-1;
				System.out.println("@@@@@@@@@@@@@@@===dbl_MeterRent==="+dbl_MeterRent);
				dbl_ServiceRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SERVICE_RENT_ADJ"))*-1;
				System.out.println("@@@@@@@@@@@@@@@===dbl_ServiceRent==="+dbl_ServiceRent);
				/*dbl_LPF = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPFPANELTY_ADJ"))*-1;
					System.out.println("@@@@@@@@@@@@@@@===dbl_LPF==="+dbl_LPF);*/
				dbl_LPSurcharge = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPSURCHARGE_ADJ"))*-1;
				System.out.println("@@@@@@@@@@@@@@@===dbl_LPSurcharge==="+dbl_LPSurcharge);	
				//....................... by AQ.....................

				//dbl_st_retailer = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ST_RETAILER"))*-1;
				//System.out.println("@@@@@@@@@@@@@@@===dbl_st_retailer==="+dbl_st_retailer);
				//dbl_it_stealmelters= Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","IT_STEALMELTERS"))*-1;
				//System.out.println("@@@@@@@@@@@@@@@===dbl_it_stealmelters==="+dbl_it_stealmelters);


				String  cat = p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST");

				if(cat.equals("B")||cat.equals("P")){	

					dbl_adv_it = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ADV_IT"))*-1;
					System.out.println("@@@@@@@@@@@@@@@===dbl_adv_it==="+dbl_adv_it);
					dbl_dssur = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","DSSUR"))*-1;
					System.out.println("@@@@@@@@@@@@@@@=== dbl_dssur ==="+dbl_dssur);

					dbl_uofsur = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","UOFSUR"))*-1;
					System.out.println("@@@@@@@@@@@@@@@=== dbl_uofsur ==="+dbl_uofsur);

					dbl_fcsur = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","FCSUR"))*-1;
					System.out.println("@@@@@@@@@@@@@@@=== dbl_fcsur ==="+dbl_fcsur);

					dbl_trsur = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","TRSUR"))*-1;
					System.out.println("@@@@@@@@@@@@@@@=== dbl_trsur ==="+dbl_trsur);


				}
				if(cat.equals("W")){
					dbl_adv_it = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ADV_IT"))*-1;
					System.out.println("@@@@@@@@@@@@@@@===dbl_adv_it==="+dbl_adv_it);
				}
			}


			/////////////////////////////////////////////////////////////////////////////////////////
			////BY: AHMAD SHEERAZ
			////DATED: 10-07-13
			////UPDATE: ADD EITTax Adjustment field similar to WithHolding income tax field
			/////////////////////////////////////////////////////////////////////////////////////////
			System.out.println("Advance income tax value after calculation = " + dbl_adv_it + " previous income tax value = " + dbl_adv_it_previous + "present advanced income tax value = " + dbl_adv_it_present);
			System.out.println("sales tax retailer after s = " + dbl_st_retailer + " previous sales tax retailer value = " + dbl_st_retailer_previous + "present sales tax retailer value = " + dbl_st_retailer_present);
			System.out.println("income tax on steal melters after calculation = " + dbl_it_stealmelters + " previous income tax on steal melters value = " + dbl_it_stealmelters_previous + "present income tax on steal melters value = " + dbl_it_stealmelters_present);

			System.out.println("dbl_dssur after calculation = " + dbl_dssur + " previous dbl_dssur  value = " + dbl_dssur_previous + "present dbl_dssur value = " + dbl_dssur_present);
			System.out.println("dbl_uofsur after calculation = " + dbl_uofsur + " previous dbl_uofsur  value = " + dbl_uofsur_previous + "present dbl_uofsur value = " + dbl_uofsur_present);

			System.out.println("dbl_fcsur after calculation = " + dbl_fcsur + " previous dbl_fcsur  value = " + dbl_fcsur_previous + "present dbl_fcsur value = " + dbl_fcsur_present);
			System.out.println("dbl_trsur after calculation = " + dbl_trsur + " previous dbl_trsur  value = " + dbl_trsur_previous + "present dbl_trsur value = " + dbl_trsur_present);

			System.out.println("dbl_AgrTariffSub after calculation = " + dbl_AgrTariffSub+ " dbl_AgrTariffSub_previous  value = " + dbl_AgrTariffSub_previous + "dbl_AgrTariffSub_present value = " + dbl_AgrTariffSub_present);
			System.out.println("dbl_AgrFixSub after calculation = " + dbl_AgrFixSub + " dbl_AgrFixSub_previous  value = " + dbl_AgrFixSub_previous + "dbl_AgrFixSub_present value = " + dbl_AgrFixSub_present);
			System.out.println("dbl_AgrGSTSub after calculation = " + dbl_AgrGSTSub + " dbl_AgrGSTSub_previous  value = " + dbl_AgrGSTSub_previous + "dbl_AgrGSTSub_present value = " + dbl_AgrGSTSub_present);


			dbl_AgrTariffSub = -1 * dbl_AgrTariffSub;
			dbl_AgrTariffSub_total = -1* dbl_AgrTariffSub_total ;
			dbl_AgrGSTSub =  -1 * dbl_AgrGSTSub;
			dbl_AgrGSTSub_total = -1* dbl_AgrGSTSub_total ;
			dbl_AgrFixSub =  -1 * dbl_AgrFixSub;
			dbl_AgrFixSub_total = -1*dbl_AgrFixSub_total ;

			System.out.println("Orignal VC = " + dbl_VariableCharges + " , After Subtraction of Agr Tariff Subsidy = " + (dbl_VariableCharges - dbl_AgrTariffSub));
			System.out.println("Orignal GST  = " + dbl_GST + " , After Subtraction of Agr GST Subsidy = " + (dbl_GST - dbl_AgrGSTSub));
			System.out.println("Orignal Fixed Charges  = " + dbl_FixedCharges + " , After Subtraction of Agr Fixed charges Subsidy = " + (dbl_FixedCharges -  dbl_AgrFixSub ));

			System.out.println("int_tariff = "+int_tariff);
			if (int_tariff == 7 || int_tariff == 8 || int_tariff == 9 || int_tariff == 10 || int_tariff == 11 || int_tariff == 12 || int_tariff == 13 || 
					int_tariff == 14 || int_tariff == 15 || int_tariff == 16 || int_tariff == 17 )
			{
				String str_query = 
						"SELECT "
								+"	SUM(CASE WHEN UBILLC_CHARGESTYPE = -1 AND UBILLC_BC_ID_REF  IN (46, 53 ,55) THEN UBILLC_COMPVALUE ELSE 0 END) CALCULATED_REBATE, "
								//			+"	SUM(CASE WHEN UBILLC_CHARGESTYPE = 31 THEN CASE WHEN UBILLC_COMPVALUE < 0 THEN UBILLC_COMPVALUE ELSE 0 END ELSE 0 END) FPA, "
								+"	SUM(CASE WHEN UBILLC_CHARGESTYPE = 31 AND UBILLC_BC_ID_REF = 14 THEN CASE WHEN UBILLC_COMPVALUE < 0 THEN UBILLC_COMPVALUE ELSE 0 END ELSE 0 END) FPA, "
								+"	SUM(CASE WHEN UBILLC_CHARGESTYPE =  1 AND UBILLC_BC_ID_REF IN (46,53,55) THEN UBILLC_COMPVALUE ELSE 0 END) POSTED_REBATE	"	
								+" FROM VU_BILLINGDETAIL_1 "
								+" INNER JOIN TBL_BILLEDCOMPONENTS ON UBILLC_UBILLD_ID_REF = UBILLD_ID "
								+" WHERE UBILLD_CUST_ID_REF= "+p_custID
								+" AND UBILLD_BILLCYC_ID_REF BETWEEN "+int_BillCycID+" - "+(int_No_of_Months-1)+" AND "+int_BillCycID
								+" AND UBILLD_BILLCYC_ID_REF > 97 ";

				Cp52TrxDocument userDoc = new Cp52TrxDocument(p_obj_UserData); // was pbl_cls_Document (same connection)
				userDoc.pbl_bln_addNewTable("INDREBATE", str_query);
				System.out.println("query is ........ checking ..... "+str_query) ;

				double dbl_cal_rebate=0,dbl_fpa=0,dbl_posted_rebate=0;
				userDoc.pbl_bln_isNextRowAvailable("INDREBATE");
				try
				{
					dbl_cal_rebate =  Double.parseDouble(userDoc.pbl_str_getData("INDREBATE", "CALCULATED_REBATE"));
				}
				catch(Exception ex){}
				try
				{
					dbl_fpa =  Double.parseDouble(userDoc.pbl_str_getData("INDREBATE", "FPA"));
				}
				catch(Exception ex){}
				try
				{
					dbl_posted_rebate =  Double.parseDouble(userDoc.pbl_str_getData("INDREBATE", "POSTED_REBATE"));
				}
				catch(Exception ex){}

				System.out.println("dbl_ind_rebate = " + dbl_ind_rebate); // by system

				if (dbl_VariableCharges <= 0)
				{
					if(dbl_posted_rebate == 0)
					{
						dbl_ind_rebate = 0;
					}
					else if(-dbl_ind_rebate <= dbl_posted_rebate)
						dbl_ind_rebate = -dbl_posted_rebate;
				}
				else
				{
					if (-dbl_fpa < -(dbl_cal_rebate+dbl_ind_rebate))
					{
						dbl_ind_rebate =  (dbl_cal_rebate+dbl_ind_rebate) - dbl_fpa - dbl_posted_rebate;   // it should be credit 

						//					dbl_ind_rebate = -( (dbl_cal_rebate+dbl_ind_rebate) - dbl_fpa - dbl_posted_rebate);
						//dbl_ind_rebate = dbl_ind_rebate - (dbl_fpa - (dbl_cal_rebate+dbl_ind_rebate));
						System.out.println("dbl_ind_rebate is checking NAJ.......... " +dbl_ind_rebate);
					}
					else 
						dbl_ind_rebate = 0;
				}

				System.out.println("CALCULATED_REBATE = " + dbl_cal_rebate);
				System.out.println("FPA = " + dbl_fpa);
				System.out.println("POSTED_REBATE = " + dbl_posted_rebate);
				System.out.println("dbl_ind_rebate = " + dbl_ind_rebate);


			}
			
			
			String  cat_list  = p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST");	
			//dbl_VariableCharges = dbl_VariableCharges - dbl_AgrTariffSub + dbl_ind_rebate+dbl_ZRIR_VAR;
//			dbl_VariableCharges = dbl_VariableCharges + dbl_ind_rebate+dbl_ZRIR_VAR;  change 2021-01-12 add new 3 comp
			System.out.println("cat_list ***********   is  "+cat_list) ;
			if(!(cat_list.equals("A")) ) {
				dbl_ISP2_TARIFF_DIFF= 0 ;
				dbl_PMREL22_DIFF = 0 ;
				dbl_WDI25_VAR = 0 ;
				dbl_WDI25_FCSUR = 0 ;
				dbl_WDI25_AQTA = 0 ;
				
				dbl_WDI25_VAR_total = 0 ;
				dbl_WDI25_FCSUR_total = 0 ;
				dbl_WDI25_AQTA_total = 0 ;
				
				
				dbl_ISP2_RELIEF = 0 ;				
				dbl_ISP2_DISCOUNT = 0 ;
				dbl_ISP2_AQTA3 = 0 ;
				dbl_ISP2_AQTA4 = 0 ;
				dbl_ISP2_AQTA5 = 0;
				dbl_ISP2_AQTA7 = 0;
				dbl_UMPL_AQTA = 0 ;
				dbl_UMPL_AQTA7 = 0 ;
				dbl_UMPL_VAR  = 0 ;
				dbl_ISP2_AQTA5_total = 0 ; dbl_ISP2_AQTA7_total = 0 ; dbl_ISP2_AQTA4_total = 0; dbl_ISP2_AQTA3_total = 0 ;
				dbl_ISP2_RELIEF_total = 0.0D;
                dbl_UMPL_VAR_total = 0.0D;
                dbl_UMPL_AQTA_total = 0.0D;
			}
			
			
			
			//dbl_VariableCharges = dbl_VariableCharges - dbl_AgrTariffSub + dbl_ind_rebate+dbl_ZRIR_VAR;
//			dbl_VariableCharges = dbl_VariableCharges + dbl_ind_rebate+dbl_ZRIR_VAR;  change 2021-01-12 add new 3 comp
//			dbl_VariableCharges = dbl_VariableCharges + dbl_ind_rebate+dbl_ZRIR_VAR+dbl_ISP2_TARIFF_DIFF+dbl_ISP2_RELIEF+dbl_ISP2_DISCOUNT;
//			dbl_VariableCharges = dbl_VariableCharges + dbl_ind_rebate+dbl_ZRIR_VAR+dbl_ISP2_TARIFF_DIFF+dbl_ISP2_RELIEF+dbl_ISP2_DISCOUNT+
//					dbl_PMREL22_DIFF; // +dbl_UMPL_AQTA+dbl_UMPL_VAR ;
//			dbl_VariableCharges_total = dbl_VariableCharges_total+  dbl_VariableCharges ;
			
// add ing here   I WANT TO USE FNC_ADJ_CMP_RELIEF PL SQL FUNCTION
			
			 dbl_cmd_relief  = 0  ; is_cmd_relief = 0 ;
			 int int_countcheck  = 0 ;
			 int int_currentbillcyc = 0 ;
			 
//			 if((cat_list.equals("A")) ) { //this was only for Aug 2024
//				 System.out.println(" Function starting here ..... " ) ;				 				 					
//				  System.out.println("{ ? = call FNC_ADJ_CMP_RELIEF("+p_custID+","+ int_UnitsAdjustedPeak_KWH +","+ int_UnitsAdjustedOffPeak_KWH +" ,"+ int_BillCycID +") }");
//			String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_ADJ_CMP_RELIEF("+p_custID+","+ int_UnitsAdjustedPeak_KWH +","+ int_UnitsAdjustedOffPeak_KWH +" ,"+ int_BillCycID +") }");
//			  if (isNumericString(str_return)) {
//					   int result = Integer.parseInt(str_return);
//					   if (result !=0 ){
//						
//						
//						   dbl_cmd_relief =  Double.parseDouble(str_return) ;
//					   } else dbl_cmd_relief = 0;
//					}
//					else dbl_cmd_relief = 0 ;
//			 }

		System.out.println("  dbl_cmd_relief 1111*******  "+dbl_cmd_relief) ;
//		if (dbl_cmd_relief != 0 )
//			   is_cmd_relief = 1;	
			
		
			
//		dbl_cmd_relief = ( dbl_ind_rebate_total) ;
			
			// adding end here 
		System.out.println("dbl_fcsur 111111111111111  "+dbl_fcsur);
		
		System.out.println("dbl_WDI25_FCSUR 111111111111  "+dbl_WDI25_FCSUR);
		
		dbl_fcsur = dbl_fcsur+(dbl_WDI25_FCSUR*-1) ;
		
		System.out.println("dbl_fcsur 2222222222222  "+dbl_fcsur);
		
		System.out.println("dbl_WDI25_VAR 111111111111  "+dbl_WDI25_VAR);
		
		dbl_fcsur_total =dbl_fcsur_total+ dbl_fcsur ;
	
		System.out.println("dbl_VariableCharges = 111111" + dbl_VariableCharges);
		dbl_VariableCharges = dbl_VariableCharges + dbl_ind_rebate+dbl_ZRIR_VAR+dbl_ISP2_TARIFF_DIFF+dbl_ISP2_RELIEF+dbl_ISP2_DISCOUNT+
				dbl_PMREL22_DIFF+(dbl_WDI25_VAR*-1) ;
//				+
//				dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA; 
		// +dbl_UMPL_AQTA+dbl_UMPL_VAR ;
		dbl_VariableCharges_total = dbl_VariableCharges_total+  dbl_VariableCharges;
		
		System.out.println("dbl_VariableCharges = 222222" + dbl_VariableCharges);;
			
			
			
			
			// adding new for aqta4 and his isp  20201-01-12 
			
			System.out.println("dbl_AQTA3 11111111 "+dbl_AQTA3) ;
			System.out.println("dbl_AQTA4 11111111 "+dbl_AQTA4) ;
			System.out.println("dbl_AQTA5 11111111 "+dbl_AQTA5) ;
			System.out.println("dbl_AQTA7 11111111 "+dbl_AQTA7) ;
			
			double result_aqta7 =  0 , result_aqta5 = 0;
			
			System.out.println("dbl_ISP2_AQTA3 11111111 "+dbl_ISP2_AQTA3) ;
			System.out.println("dbl_ISP2_AQTA4 11111111 "+dbl_ISP2_AQTA4) ;
			System.out.println("dbl_ISP2_AQTA5 11111111 "+dbl_ISP2_AQTA5) ;
			System.out.println("dbl_ISP2_AQTA7 11111111 "+dbl_ISP2_AQTA7) ;
			dbl_AQTA3 = dbl_AQTA3 + dbl_ISP2_AQTA3 ;
			dbl_AQTA3_total = dbl_AQTA3_total+ dbl_AQTA3;
			dbl_AQTA4 = dbl_AQTA4 + dbl_ISP2_AQTA4 ;
			dbl_AQTA4_total = dbl_AQTA4_total+ dbl_AQTA4;
//			dbl_AQTA5 = dbl_AQTA5+dbl_ISP2_AQTA5 ;    86            dbl_WDI25_AQTA
			
			double double_aqta5And7 = (dbl_AQTA5+dbl_AQTA7);
			
			if (double_aqta5And7 ==0 ){
				double_aqta5And7 = 1;
			}
			
			result_aqta5 =  ((dbl_WDI25_AQTA*dbl_AQTA5 )/(double_aqta5And7)); // taking weighted average of result_aqta5 
			
			System.out.println("result_aqta5 11111111 "+result_aqta5) ;
			result_aqta5 =  Math.round(result_aqta5 * 100.0) / 100.0;     // rounding up to 2
			
			System.out.println("result_aqta5 2222222 "+result_aqta5) ;
			
			dbl_AQTA5 = dbl_AQTA5+dbl_ISP2_AQTA5+(result_aqta5*-1)  ;
			
		
//			dbl_AQTA5 =  (dbl_WDI25_AQTA*dbl_AQTA5 )/(dbl_AQTA5+dbl_AQTA7) ;
			
			dbl_AQTA5_total = dbl_AQTA5_total+ dbl_AQTA5 ;
//			dbl_AQTA7 = dbl_AQTA7+dbl_ISP2_AQTA7 ;         91
			
			
			result_aqta7 =  ((dbl_WDI25_AQTA*dbl_AQTA7 )/(double_aqta5And7)); // taking weighted average of result_aqta7 
			
			System.out.println("result_aqta7 11111111 "+result_aqta7) ;
			result_aqta7 =  Math.round(result_aqta7 * 100.0) / 100.0;     // rounding up to 2
			
			System.out.println("result_aqta7 22222222 "+result_aqta7) ;
				
			dbl_AQTA7 = dbl_AQTA7+dbl_ISP2_AQTA7  + ( result_aqta7*-1  );      
			dbl_AQTA7_total = dbl_AQTA7_total+ dbl_AQTA7;
			
			
			
			System.out.println("dbl_AQTA3 2222222 "+dbl_AQTA3) ;
			System.out.println("dbl_AQTA4 2222222 "+dbl_AQTA4) ;
			System.out.println("dbl_AQTA5 22222222 "+dbl_AQTA5) ;
			System.out.println("dbl_AQTA7 2222222 "+dbl_AQTA7) ;
			
			// adding new for aqta4 and his isp  20201-01-12  end
			
			
			System.out.println("dbl_VariableCharges_total ==  " + dbl_VariableCharges_total);
			
			
			//dbl_GST             = dbl_GST - dbl_AgrGSTSub ;
			//dbl_GST             = 0;
			//dbl_FixedCharges    = dbl_FixedCharges - dbl_AgrFixSub;
			//dbl_FixedCharges    = 0;	


			//dbl_TotalAdjustmentAmount = dbl_ind_rebate + dbl_AgrFixSub + dbl_AgrGSTSub + dbl_AgrTariffSub + dbl_ED + dbl_GST + dbl_GST_Subsidy + dbl_NJS + dbl_VariableCharges + dbl_IncomeTax + dbl_EITTax + dbl_FTax + dbl_SalesTax + dbl_SeasonalCharges + dbl_EQSur + dbl_FixedCharges + dbl_MeterRent + dbl_ServiceRent + dbl_LPSurcharge + dbl_LPF + dbl_adv_it + dbl_st_retailer + dbl_it_stealmelters + dbl_dssur + dbl_uofsur + dbl_fcsur + dbl_trsur+dbl_additional_sal_tax+
			//	dbl_ZRIR_VAR 
			//				+dbl_ZRIR_FIX +dbl_ZRIR_NJS +dbl_ZRIR_SEASIONAL +dbl_ZRIR_FC 
			//; 

//			
//			String str_adjcheck = " dbl_ED  "+dbl_ED+" dbl_GST  "+dbl_GST+" dbl_NJS  "+dbl_NJS+" dbl_VariableCharges   "+dbl_VariableCharges+" \n " 
//					+" 	+ dbl_IncomeTax "+dbl_IncomeTax+" dbl_EITTax "+dbl_EITTax+" dbl_FTax "+dbl_FTax+" dbl_SalesTax "+dbl_SalesTax+" dbl_SeasonalCharges "+dbl_SeasonalCharges+" \n" 
//					+" 	+ dbl_EQSur "+dbl_EQSur+" dbl_FixedCharges "+dbl_FixedCharges+" dbl_MeterRent  "+dbl_MeterRent+" dbl_ServiceRent  "+dbl_ServiceRent+" dbl_LPSurcharge "+dbl_LPSurcharge+"  \n" 
//					+" + dbl_LPF "+dbl_LPF+" dbl_adv_it "+dbl_adv_it+" dbl_st_retailer "+dbl_st_retailer+" dbl_it_stealmelters "+dbl_it_stealmelters+" dbl_dssur "+dbl_dssur+"  \n" 
//					+" 	+ dbl_uofsur "+dbl_uofsur+" dbl_fcsur "+dbl_fcsur+" dbl_trsur   "+dbl_trsur+"  dbl_additional_sal_tax  "+dbl_additional_sal_tax+"   dbl_AQTA  "+dbl_AQTA+"  \n dbl_AQTA2  "+dbl_AQTA2+" dbl_ADMC  "+dbl_ADMC+" dbl_AQTA3   "+dbl_AQTA3+" " 
//					+ " dbl_AQTA4   \n "+dbl_AQTA4+" dbl_AQTA5   "+dbl_AQTA5+"   dbl_UMPL_VAR   "+dbl_UMPL_VAR+" dbl_UMPL_AQTA   \n"+dbl_UMPL_AQTA+"  "  ;
//			
//			String str_adjcheck1 = " dbl_ED  "+dbl_ED+" + "+dbl_GST+" +  "+dbl_NJS+" +   "+dbl_VariableCharges+"  " 
//					+" 	+ + "+dbl_IncomeTax+" + "+dbl_EITTax+" + "+dbl_FTax+" + "+dbl_SalesTax+" + "+dbl_SeasonalCharges+" " 
//					+" 	+ + "+dbl_EQSur+" + "+dbl_FixedCharges+" +  "+dbl_MeterRent+" +  "+dbl_ServiceRent+" + "+dbl_LPSurcharge+"  \n" 
//					+" + + "+dbl_LPF+" + "+dbl_adv_it+" + "+dbl_st_retailer+" + "+dbl_it_stealmelters+" + "+dbl_dssur+"  " 
//					+" 	+ + "+dbl_uofsur+" + "+dbl_fcsur+" +   "+dbl_trsur+"  +  "+dbl_additional_sal_tax+"   +  "+dbl_AQTA+"   +  "+dbl_AQTA2+" +  "+dbl_ADMC+" +   "+dbl_AQTA3+" " 
//					+ " +   + "+dbl_AQTA4+" +   "+dbl_AQTA5+"   +   "+dbl_UMPL_VAR+" +   "+dbl_UMPL_AQTA+"  "  ;
//			
//			
//			System.out.println("str_adjcheck .************  ====  " + str_adjcheck);
//			System.out.println("str_adjcheck1 .***********  ===  " + str_adjcheck1);
			
			System.out.println("dbl_ED = " + dbl_ED);
			System.out.println("dbl_GST = " + dbl_GST);
			System.out.println("dbl_NJS = " + dbl_NJS);
			System.out.println("dbl_VariableCharges = " + dbl_VariableCharges);
			System.out.println("dbl_IncomeTax = " + dbl_IncomeTax);
			System.out.println("dbl_EITTax = " + dbl_EITTax);
			System.out.println("dbl_FTax = " + dbl_FTax);
			System.out.println("dbl_SalesTax = " + dbl_SalesTax);
			System.out.println("dbl_SeasonalCharges = " + dbl_SeasonalCharges);
			System.out.println("dbl_EQSur = " + dbl_EQSur);
			System.out.println("dbl_FixedCharges = " + dbl_FixedCharges);
			System.out.println("dbl_MeterRent = " + dbl_MeterRent);
			System.out.println("dbl_ServiceRent = " + dbl_ServiceRent);
			System.out.println("dbl_LPSurcharge = " + dbl_LPSurcharge);
			System.out.println("dbl_LPF = " + dbl_LPF);
			System.out.println("dbl_LPF_total = " + dbl_LPF_total);
			
			
			
			System.out.println("dbl_adv_it = " + dbl_adv_it);
			System.out.println("dbl_st_retailer = " + dbl_st_retailer);
			System.out.println("dbl_it_stealmelters = " + dbl_it_stealmelters);
			System.out.println("dbl_dssur = " + dbl_dssur);
			System.out.println("dbl_uofsur = " + dbl_uofsur);
			System.out.println("dbl_fcsur = " + dbl_fcsur);
			System.out.println("dbl_trsur = " + dbl_trsur);
			System.out.println("dbl_additional_sal_tax = " + dbl_additional_sal_tax);
			System.out.println("dbl_AQTA = " + dbl_AQTA);
			System.out.println("dbl_AQTA2 = " + dbl_AQTA2);
			System.out.println("dbl_ADMC = " + dbl_ADMC);
			System.out.println("dbl_AQTA3 = " + dbl_AQTA3);
			System.out.println("dbl_AQTA4 = " + dbl_AQTA4);
			System.out.println("dbl_AQTA5 = " + dbl_AQTA5);
			System.out.println("dbl_AQTA7 = " + dbl_AQTA7);
			System.out.println("dbl_UMPL_VAR = " + dbl_UMPL_VAR);
			System.out.println("dbl_UMPL_AQTA = " + dbl_UMPL_AQTA);
			System.out.println("dbl_UMPL_AQTA7 = " + dbl_UMPL_AQTA7);
			
			System.out.println("dbl_WDI25_VAR = " + dbl_WDI25_VAR);
			System.out.println("dbl_WDI25_FCSUR = " + dbl_WDI25_FCSUR);
			System.out.println("dbl_WDI25_AQTA = " + dbl_WDI25_AQTA);

			
			
			dbl_TotalAdjustmentAmount = dbl_ED + dbl_GST + dbl_NJS + dbl_VariableCharges 
					+ dbl_IncomeTax + dbl_EITTax + dbl_FTax + dbl_SalesTax + dbl_SeasonalCharges
					+ dbl_EQSur + dbl_FixedCharges + dbl_MeterRent + dbl_ServiceRent + dbl_LPSurcharge 
					+ dbl_LPF + dbl_adv_it + dbl_st_retailer + dbl_it_stealmelters + dbl_dssur
					+ dbl_uofsur + dbl_fcsur + dbl_trsur+dbl_additional_sal_tax+dbl_AQTA+dbl_AQTA2+dbl_ADMC+dbl_AQTA3+
					dbl_AQTA4+dbl_AQTA5+dbl_AQTA7 + dbl_UMPL_VAR + dbl_UMPL_AQTA+
					dbl_UMPL_AQTA7 ;
//					(-1)*(dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA) ; //+ dbl_cmd_relief;
			dbl_TotalAdjustmentAmount_total = dbl_TotalAdjustmentAmount_total+dbl_TotalAdjustmentAmount ;
         
			double dbl_TotalSubsidy = dbl_ind_rebate + dbl_AgrFixSub + dbl_AgrGSTSub + dbl_AgrTariffSub + dbl_GST_Subsidy 
					+dbl_ZRIR_VAR+dbl_ZRIR_FIX +dbl_ZRIR_NJS +dbl_ZRIR_SEASIONAL +dbl_ZRIR_FC+
					dbl_ZRIR_AQTA1+dbl_ZRIR_AQTA2+dbl_ZRIR_AQTA3+dbl_ZRIR_AQTA4+dbl_ZRIR_AQTA5+dbl_ZRIR_AQTA7+dbl_ZRIR_ADMC+ 
					dbl_ISP2_TARIFF_DIFF +dbl_ISP2_RELIEF+dbl_ISP2_DISCOUNT+dbl_ISP2_AQTA3+
					+dbl_PMREL22_DIFF+
					dbl_ISP2_AQTA4+dbl_ISP2_AQTA5 +dbl_ISP2_AQTA7
					+(dbl_WDI25_VAR*-1)+(dbl_WDI25_FCSUR*-1)+(dbl_WDI25_AQTA*-1)
					; //+ (-1*dbl_cmd_relief); // +dbl_UMPL_VAR+dbl_UMPL_AQTA; 
			
			
			System.out.println("dbl_TotalAdjustmentAmount  is *********   "+dbl_TotalAdjustmentAmount) ;
			
			dbl_TotalSubsidy_total = dbl_TotalSubsidy_total+dbl_TotalSubsidy;
			
		int total_khw_units = 	int_UnitsAdjustedOffPeak_KWH+int_UnitsAdjustedPeak_KWH ;
		
		String delete_Rec = "Delete from ADJUSTMENT_HISTORY " +
				" where AH_record_id = " + p_recID + " and  AH_BILLCYC_ID_REF = " + int_BillCycID;
        p_obj_UserData.pbl_stc_rst_executeQueryCommitted(delete_Rec); // committed at once like Compiere (FNC_GET_FPA is autonomous)
        
        double dbl_WDI_TOTAL = dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA ;
        
        
        if (dbl_WDI_TOTAL != 0){ // WDI ONLY FOR 3 MONTHS
        	
        	dbl_WE_USPS_KWH_UNIT2 = dbl_WE_USPS_KWH_UNIT2*-1;
        	dbl_WE_USPS_KWH_UNIT1 = dbl_WE_USPS_KWH_UNIT1*-1;
        	
        	String delete_Rec1 = "Delete from WDI25_RELIEFDATA_ADJ " +
    				" where RECORD_ID = " + p_recID + " and  WDIRDA_BILLCYC_ID_REF = " + int_BillCycID;
            p_obj_UserData.pbl_stc_rst_executeQueryCommitted(delete_Rec1); // committed at once like Compiere (FNC_GET_FPA is autonomous)
        
        String str_insert_RELIEF = " INSERT INTO WDI25_RELIEFDATA_ADJ  \n"
        		+" (RECORD_ID ,WDIRDA_BILLCYC_ID_REF  , WDIRDA_CUST_ID_REF    , WDIRDA_OFFPEAK_UNITS    \n"
        		+" , WDIRDA_PEAK_UNITS  , WDIRDA_TOTALRELIEF_UNITS  , WDIRDA_VAR  , WDIRDA_FC  , WDIRDA_AQTA  , WDIRDA_TOTALRELIEF  \n" 
        		+" ) VALUES ( "+p_recID+" , "+int_BillCycID+" ,"+p_custID+" , "+dbl_WE_USPS_KWH_UNIT1+"," +
        				""+dbl_WE_USPS_KWH_UNIT2+" ,"+(dbl_WE_USPS_KWH_UNIT1+dbl_WE_USPS_KWH_UNIT2)+" ," +
        			" ROUND("+dbl_WDI25_VAR+",3)  , ROUND( "+dbl_WDI25_FCSUR+",3) , ROUND("+dbl_WDI25_AQTA+",3)  ,ROUND(  " +
        					""+dbl_WDI_TOTAL+",3) )  "  ;
        p_obj_UserData.pbl_stc_rst_executeQueryCommitted(str_insert_RELIEF); // committed at once like Compiere (FNC_GET_FPA is autonomous)
        }
          
         
			
		String str_insertino = "	insert into ADJUSTMENT_HISTORY ( \n"
					+" AH_record_id  , \n"
					+" AH_POSTED_BILLCYC_ID_REF , \n"
					+" AH_BILLCYC_ID_REF , \n"
					+" AH_CATEGORY , \n"
					+" AH_CUST_ID_REF , \n" 
					+" AH_OP_ADJUSTED_UNITS , \n"
					+" AH_P_ADJUSTED_UNITS , \n"
					+" AH_TOTAL_ADJUSTED_UNITS , \n"
					+" AH_ELECTRICITY_DUTY_ADJ , \n"
					+" AH_REBATE , \n"
					+" AH_AQTA , \n"
					+" AH_AQTA2 , \n"
					+" AH_AQTA3 , \n"
					+" AH_AQTA4 , \n"
					+" AH_AQTA5 , \n"
					+" AH_AQTA7 , \n"
					+" AH_ADMC , \n"	
					+" AH_GST_ADJ , \n"
					+" AH_GSTSUBSIDY_ADJ , \n"
					+" AH_NJSURCHARGE_ADJ , \n"
					+" AH_VARIABLE_CHARGES_ADJ , \n"
					+" AH_DSSUR , \n"
					+" AH_UOFSUR , \n"
					+" AH_FCSUR , \n"
					+" AH_TRSUR , \n"
					+" AH_AGR_TARIFF_SUBSIDY , \n"
					+" AH_AGR_FIXCHARGE_SUBSIDY , \n"
					+" AH_AGR_GST_SUBSIDY , \n"
					+" AH_FIXED_CHARGES_ADJ , \n"
					+" AH_WHITAX_ADJ , \n"
					+" AH_EITTAX_ADJ , \n"
					+" AH_F_Tax , \n"
					+" AH_SALESTAX_ADJ , \n"
					+" AH_SEASONAL_CHARGES_ADJ , \n"
					+" AH_EQ_SURCHARGE , \n"
					+" AH_ADV_IT , \n"
					+" AH_ST_RETAILER , \n"
					+" AH_IT_STEALMELTERS , \n"
					+" AH_TOTAL_ADJUSTMENT , \n"
					+" AH_SUBSIDY_TOTAL , \n"
					+" AH_ADDITIONAL_SALES_TAX , \n"
					+" AH_ZRIR_VAR , \n"
					+" AH_ZRIR_FIX , \n"
					+" AH_ZRIR_NJS , \n"
					+" AH_ZRIR_SEASIONAL , \n"
					+" AH_ZRIR_FC , \n"
					+" AH_ZRIR_AQTA1 , \n"
					+" AH_ZRIR_AQTA2 , \n"
					+" AH_ZRIR_AQTA3 , \n"
					+" AH_ZRIR_AQTA4 , \n"
					+" AH_ZRIR_AQTA5 , \n"
					+" AH_ZRIR_AQTA7 , \n"
					+" AH_ZRIR_ADMC , \n"
					+" AH_ISP2_TARIFF_DIFF	 , \n"
					+" AH_PMREL22	 , \n"
					+" AH_ISP2_RELIEF , \n"
					+" AH_ISP2_DISCOUNT , \n"
					+" AH_ISP2_AQTA3 , \n"
					+" AH_ISP2_AQTA4 , \n"
					+" AH_ISP2_AQTA5 , \n"
					+" AH_ISP2_AQTA7 , \n"
					+" AH_UMPL_AQTA , \n"
					+" AH_UMPL_AQTA7 , \n"  
					+" AH_UMPL_VAR , \n"
					+" AH_NET_BILLEDUNITS , \n"  
					 +" AH_TRF_CODE    \n"
					+" ) values ( "+p_recID+" , (select billcyc_id From tbl_md_billingcycles where billcyc_iscurrent = 1) , "+int_BillCycID+" ,  " +
					" '"+str_CATEGORY_LIST+"' ,"+p_custID+" , "+int_UnitsAdjustedOffPeak_KWH+" , "+int_UnitsAdjustedPeak_KWH+" , "+total_khw_units+"  ," +
					  " "+dbl_ED+" ,case when "+is_cmd_relief +" = 1 then "+dbl_cmd_relief+" else "+dbl_ind_rebate+"   end  ,"+dbl_AQTA+"  ,"+dbl_AQTA2+"  ,"+dbl_AQTA3+"   ,"+dbl_AQTA4+" , " +
					  "  "+dbl_AQTA5+"  ,"+dbl_AQTA7+" , "+dbl_ADMC+" , "+dbl_GST+" , "+dbl_GST_Subsidy+" ," +
					  		" "+dbl_NJS+" , " +
					  		" "+dbl_VariableCharges+" , " +
					  		" "+dbl_dssur+" , " +
					  		" "+dbl_uofsur+" , " +
					  		" "+dbl_fcsur+" , " +
					  		" "+dbl_trsur+" , " +
					  		" "+ dbl_AgrTariffSub+" , " +
					  		" "+dbl_AgrFixSub+" , " +
					  		" "+dbl_AgrGSTSub+" , " +
					  		" "+dbl_FixedCharges+" , " + 
					  		" "+dbl_IncomeTax+" , " +
					  		" "+dbl_EITTax+" , " +
					  		" "+dbl_FTax+" , " +
					  		" "+dbl_SalesTax+" , " +
					  		" "+dbl_SeasonalCharges+" , " +
					  		" "+dbl_EQSur+" , " +
					  		" "+dbl_adv_it+" , " +
					  		" "+dbl_st_retailer+" , " +
					  		" "+dbl_it_stealmelters+" , " +
					  		" "+dbl_TotalAdjustmentAmount+" , " +
					  		" "+dbl_TotalSubsidy+" , " +
					  		" "+dbl_additional_sal_tax+" , " +
					  		" "+dbl_ZRIR_VAR+" , " +
					  		" "+dbl_ZRIR_FIX+" , " +
					  		" "+dbl_ZRIR_NJS+" , " +
					  		" "+dbl_ZRIR_SEASIONAL+" , " +
					  		" "+dbl_ZRIR_FC+" , " +
					  		" "+dbl_ZRIR_AQTA1+" , " +
					  		" "+dbl_ZRIR_AQTA2+" , " +
					  		" "+dbl_ZRIR_AQTA3+" , " +
					  		" "+dbl_ZRIR_AQTA4+" , " +
					  		" "+dbl_ZRIR_AQTA5+" , " +
					  		" "+dbl_ZRIR_AQTA7+" , " +
					  		" "+dbl_ZRIR_ADMC+" , " +
					  		" "+dbl_ISP2_TARIFF_DIFF+" , " +			
					  		" "+dbl_PMREL22_DIFF+" , " +			
					  		" "+dbl_ISP2_RELIEF+" , " +
					  		" "+dbl_ISP2_DISCOUNT+" , " +
					  		" "+dbl_ISP2_AQTA3+" , " +
					  		" "+dbl_ISP2_AQTA4+" , " +
					  		" "+dbl_ISP2_AQTA5+" , " +
					  		" "+dbl_ISP2_AQTA7+" , " +
					  		" "+dbl_UMPL_AQTA+" , " +
					  		" "+dbl_UMPL_AQTA7+" , " +
					  		" "+dbl_UMPL_VAR+" , " +
					  		" "+int_total_kwh_net+" , " +
					  		" "+int_trf_code+"  " +
					  		")  \n"  ;							
		System.out.println("ADJUSTMENT_HISTORY********   Query==="+str_insertino);
		p_obj_UserData.pbl_stc_rst_executeQueryCommitted(str_insertino); // committed at once like Compiere (FNC_GET_FPA is autonomous)
			
	
		double  douFPA_ETAX = 0 ;
		double dbl_posted_rebate = 0.0D;
		double  douFPA_GST = 0 ;
		double  douFPA_VC = 0 ;
		double  douFPA_ED = 0 ;
		double  douFPA_FTAX = 0 ;
		double douFPA_RSTAX =0 ;
		double  douFPA_IT = 0 ;
		double  douFPA_AITAX = 0 ;
		double total_adjFPA = 0;
		
		
        System.out.println("*************  total_adj_khw is "+total_adj_khw);
		
   
//        if (!str_CATEGORY_LIST.equals("F")) {
        
        
//		query = "SELECT VAR_CHRG, ED_CHRG, GST_CHRG, E_TAX, F_TAX, ADV_ITAX, RETAILER_STAX, IT_CHRG " +
//			" FROM TABLE(FNC_GET_FPA("+p_recID+" ,"+p_custID+" ,"+int_BillCycID+","+int_No_of_Months+","+total_adj_khw+")) " ;	
        
        if ( int_BillCycID > 151){
//        query = "SELECT nvl(VAR_CHRG,0) VAR_CHRG,  nvl(ED_CHRG,0) ED_CHRG,  nvl(GST_CHRG,0) GST_CHRG,  nvl(E_TAX,0) E_TAX,  nvl(F_TAX,0) F_TAX,  nvl(ADV_ITAX,0) ADV_ITAX,  nvl(RETAILER_STAX,0) RETAILER_STAX,  nvl(IT_CHRG,0) IT_CHRG " +
//    			" FROM TABLE(FNC_GET_FPA("+p_recID+" ,"+p_custID+" ,"+int_BillCycID+",1,"+total_khw_units+")) " ;
        	 query = "SELECT nvl(VAR_CHRG,0) VAR_CHRG,  nvl(ED_CHRG,0) ED_CHRG,  nvl(GST_CHRG,0) GST_CHRG,  nvl(E_TAX,0) E_TAX,  nvl(F_TAX,0) F_TAX,  nvl(ADV_ITAX,0) ADV_ITAX,  nvl(RETAILER_STAX,0) RETAILER_STAX,  nvl(IT_CHRG,0) IT_CHRG " +
         			" FROM TABLE(FNC_GET_FPA("+p_recID+" ,"+p_custID+" ,"+int_BillCycID+",1,"+total_khw_units+")) " ;		
         
	     ResultSet rst1  =  p_obj_UserData.pbl_stc_rst_executeQueryCommitted(query); // autonomous FNC_GET_FPA needs the committed ADJUSTMENT_HISTORY row
	
	System.out.println("query is ^^^^^^^^^^  "+query);
	
	try
	{
		if(rst1.next())
		{
			douFPA_VC = rst1.getDouble("VAR_CHRG")*1;
			System.out.println(" ***************  douFPA_VC "+douFPA_VC );
			
			douFPA_VC_NET = douFPA_VC_NET+ douFPA_VC ;
			
			douFPA_ED = rst1.getDouble("ED_CHRG")*1;
			System.out.println(" **************  douFPA_ED "+douFPA_ED );
			douFPA_ED_NET = douFPA_ED_NET+ douFPA_ED ;
			
			douFPA_GST = rst1.getDouble("GST_CHRG")*1;
			System.out.println(" **************  douFPA_GST "+douFPA_GST );
			
			douFPA_GST_NET =douFPA_GST_NET+ douFPA_GST ;
			
			douFPA_ETAX = rst1.getDouble("E_TAX")*1;
			System.out.println(" **************  douFPA_ETAX "+douFPA_ETAX );
			
			douFPA_ETAX_NET = douFPA_ETAX_NET+ douFPA_ETAX ;
			
			douFPA_FTAX = rst1.getDouble("F_TAX")*1;
			System.out.println(" **************  douFPA_FTAX "+douFPA_FTAX );
			
			douFPA_FTAX_NET = douFPA_FTAX_NET+ douFPA_FTAX ;
			
			douFPA_AITAX = rst1.getDouble("ADV_ITAX")*1;
			System.out.println(" ***************  douFPA_ATAX "+douFPA_AITAX );
			
			douFPA_AITAX_NET = douFPA_AITAX_NET+ douFPA_AITAX;
			
			douFPA_RSTAX = rst1.getDouble("RETAILER_STAX")*1;
			System.out.println(" ***************  FPA_RSTAX "+douFPA_RSTAX );
			
			douFPA_RSTAX_NET = douFPA_RSTAX_NET+ douFPA_RSTAX ;
			

			
			douFPA_IT = rst1.getDouble("IT_CHRG")*1;
			System.out.println(" *************  FPA_PVTAGR_GST_SUB "+douFPA_IT );		
			
			douFPA_IT_NET = douFPA_IT_NET+douFPA_IT ;
			
			total_adjFPA =  douFPA_ETAX + douFPA_GST +douFPA_VC +douFPA_ED  +douFPA_FTAX + douFPA_RSTAX  +
					douFPA_IT+douFPA_AITAX  + total_adjFPA ;
			
			total_adjFPA_NET = total_adjFPA_NET +total_adjFPA ;
			
		}
	   }catch(Exception e){e.printStackTrace();}
	 }
	
//	 } // Category 
		
 }	// End loop
			
	 double dou_total_adj  = 0 ;
		dou_total_adj = total_adjFPA_NET+dbl_TotalAdjustmentAmount_total;		
			
		
		

			String Query = "update cp_category set ELECTRICITY_DUTY_ADJ = "+dbl_ED_total
//		case when "+is_cmd_relief +" = 1 then "+dbl_cmd_relief+" else "+dbl_ind_rebate+"   end 
					+" , REBATE =  case when "+is_cmd_relief +" = 1 then "+dbl_cmd_relief+" else    -1*"+dbl_ind_rebate_total+" END "
//					+" , REBATE = "+dbl_ind_rebate_total
					+" , AQTA = "+dbl_AQTA_total
					+" , AQTA2 = "+dbl_AQTA2_total
					+" , AQTA3 = "+dbl_AQTA3_total
					+" , AQTA4 = "+dbl_AQTA4_total
					+" , AQTA5 = "+dbl_AQTA5_total
					+" , AQTA7 = "+dbl_AQTA7_total
					+" , ADMC = "+dbl_ADMC_total
					
					
					+" , GST_ADJ = "+dbl_GST_total
					+" , GSTSUBSIDY_ADJ = -1*"+dbl_GST_Subsidy_total
					+" , NJSURCHARGE_ADJ = "+dbl_NJS_total
					+" , VARIABLE_CHARGES_ADJ = "+dbl_VariableCharges_total
					+" , DSSUR = "+dbl_dssur_total
					+" , UOFSUR  = "+dbl_uofsur_total
					+" , FCSUR = "+dbl_fcsur_total
					+" , TRSUR  = "+dbl_trsur_total
					+" , AGR_TARIFF_SUBSIDY = -1* "+ dbl_AgrTariffSub_total
					+" , AGR_FIXCHARGE_SUBSIDY = -1* " + dbl_AgrFixSub_total
					+" , AGR_GST_SUBSIDY =  -1* "+ dbl_AgrGSTSub_total
					+" , FIXED_CHARGES_ADJ = "+dbl_FixedCharges_total 
					+" , WHITAX_ADJ = "+dbl_IncomeTax_total
					+" , EITTAX_ADJ = "+dbl_EITTax_total
					+" , F_Tax = "+dbl_FTax_total
					+" , SALESTAX_ADJ = "+dbl_SalesTax_total
					+" , SEASONAL_CHARGES_ADJ = "+dbl_SeasonalCharges_total
					+" , EQ_SURCHARGE = "+dbl_EQSur_total
					+" , ADV_IT = "+dbl_adv_it_total
					+" , ST_RETAILER = "+dbl_st_retailer_total
					+" , IT_STEALMELTERS = "+dbl_it_stealmelters_total
					+" , TOTAL_ADJUSTMENT = "+dbl_TotalAdjustmentAmount_total
					+" , EMPTY = -1*"+dbl_TotalSubsidy_total 
					+" , ADDITIONAL_SALES_TAX = "+dbl_additional_sal_tax_total
					+" , ZRIR_VAR = -1*"+dbl_ZRIR_VAR_total
					+" , ZRIR_FIX  = -1*"+dbl_ZRIR_FIX_total
					+" , ZRIR_NJS  = -1*"+dbl_ZRIR_NJS_total
					+" , ZRIR_SEASIONAL = -1*"+dbl_ZRIR_SEASIONAL_total
					+" , ZRIR_FC = -1*"+dbl_ZRIR_FC_total
					+" , ZRIR_AQTA1 = -1*"+dbl_ZRIR_AQTA1_total
					+" , ZRIR_AQTA2 = -1*"+dbl_ZRIR_AQTA2_total
					+" , ZRIR_AQTA3 = -1*"+dbl_ZRIR_AQTA3_total
					+" , ZRIR_AQTA4 = -1*"+dbl_ZRIR_AQTA4_total
					+" , ZRIR_AQTA5 = -1*"+dbl_ZRIR_AQTA5_total
					+" , ZRIR_AQTA7 = -1*"+dbl_ZRIR_AQTA7_total
					+" , ZRIR_ADMC = -1*"+dbl_ZRIR_ADMC_total
					+" ,ISP2_TARIFF_DIFF = -1*"+dbl_ISP2_TARIFF_DIFF_total
					
					+" ,PMREL22 = -1*"+dbl_PMREL22_DIFF_total   
					// add new 2024-12-26
//					+" ,WDI25_VAR = -1*"+dbl_WDI25_VAR_total
//					+" ,WDI25_FCSUR = -1*"+dbl_WDI25_FCSUR_total
//					+" ,WDI25_AQTA = -1*"+dbl_WDI25_AQTA_total 
					+" ,WDI25_VAR = "+dbl_WDI25_VAR_total
					+" ,WDI25_FCSUR = "+dbl_WDI25_FCSUR_total
					+" ,WDI25_AQTA = "+dbl_WDI25_AQTA_total 
					

					
					+" , LPFPANELTY_ADJ = "+dbl_LPF_total
					
//					+", = "
					+" ,ISP2_RELIEF = -1*"+dbl_ISP2_RELIEF_total
					+" ,ISP2_DISCOUNT= -1*"+dbl_ISP2_DISCOUNT_total
					+" ,ISP2_AQTA3 = -1*"+dbl_ISP2_AQTA3_total
					+" ,ISP2_AQTA4 = -1*"+dbl_ISP2_AQTA4_total
					+" ,ISP2_AQTA5 = -1*"+dbl_ISP2_AQTA5_total
					+" ,ISP2_AQTA7 = -1*"+dbl_ISP2_AQTA7_total
                    +" ,UMPL_AQTA =  "+dbl_UMPL_AQTA_total
                    +" ,UMPL_AQTA7 =  "+dbl_UMPL_AQTA7_total
					+" ,UMPL_VAR =   "+dbl_UMPL_VAR_total
					+" , FPA_ETAX = "+douFPA_ETAX_NET 
				    +" , FPA_GST = "+douFPA_GST_NET 
				    +" , FPA_VC = "+douFPA_VC_NET 
				    +" , FPA_ED = "+douFPA_ED_NET 
//				    +" , FPA_EQSUR = "+douFPA_EQSUR
				    +" , FPA_FTAX = "+douFPA_FTAX_NET 
				    +" , FPA_STR = "+douFPA_RSTAX_NET 
//				    +" , FPA_PAGS = "+douFPA_PAGS
				    +" , FPA_IT = "+douFPA_IT_NET 
				    +" , FPA_AITAX = "+douFPA_AITAX_NET 
//				    +" , FPA_ZRIR_VAR = "+douFPA_ZRIR_Var
				    +" , FPA_TOTAL = "+total_adjFPA_NET 
				    +" , FPA_BILL_ADJ_TOTAL = "+dou_total_adj
				    
				    
				  
//				    total_adjFPA =  douFPA_ETAX + douFPA_GST +douFPA_VC +douFPA_ED +douFPA_EQSUR +douFPA_FTAX + douFPA_RSTAX +douFPA_PAGS +
//						douFPA_IT+douFPA_AITAX + douFPA_ZRIR_Var + total_adjFPA
					
					//+" ,UMPL_AQTA = -1*"+dbl_UMPL_AQTA
					//+" ,UMPL_VAR = -1*"+dbl_UMPL_VAR 
					
					+"  where CU_NAMECONTACTS_DETAIL_ID = "+p_recID+" ";

			///////////////////////////////END UPDATE////////////////////////////////////////////////
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="+Query);
			p_obj_UserData.pbl_stc_rst_executeQuery(Query);


			Query = "update CP_SUBSIDIES_ADJUSTEMENTS set PROVINCIAL_OTHERS_ADJ = "+dbl_AgriSubPrv_total+", FEDERAL_OTHERS_ADJ = "+dbl_AgriSubFed_total+",AGRICULTURETODRELESF = "+dbl_AgriTODRelief_total+" where CU_NAMECONTACTS_DETAIL_ID = "+p_recID+" ";
			p_obj_UserData.pbl_stc_rst_executeQuery(Query);
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="+Query);
			 	
			int int_toal_adj_fordisplay = int_UnitsChargedOffPeak_KWH_for_display+int_UnitsChargedPeak_KWH_for_display ;


			Query = "update CP_TOTALUNITS set CALCULATE_ADJUSTMENTS = 'N' , UNITS_CHARGED = "+int_toal_adj_fordisplay+" ," +
					" UNITS_CHARGED_OFFPEAK_KWH = "+int_UnitsChargedOffPeak_KWH_for_display+" ," +
					" UNITS_CHARGED_PEAK_KWH    = "+int_UnitsChargedPeak_KWH_for_display+" ," +
					" UNITS_CHARGED_OFFPEAK_KVARH    = "+int_UnitsChargedOffPeak_KVARH_for_display+" ," +
					" UNITS_CHARGED_PEAK_KVARH    = "+int_UnitsChargedPeak_KVARH_for_display+" ," +
					" UNITS_CHARGED_PEAK_MDI    = "+int_UnitsChargedPeak_MDI_for_display+" ," +
					" UNITS_CHARGED_OFFPEAK_MDI    = "+int_UnitsChargedOffPeak_MDI_for_display+" " +
					"   where CU_NAMECONTACTS_DETAIL_ID = "+p_recID+" ";
			
			System.out.println("Query  for update CP_TOTALUNITS  is * \n "+Query);
			p_obj_UserData.pbl_stc_rst_executeQuery(Query);

			Query =  " Update CP_BUTTONS set SUBMIT = 'Y' where CU_NAMECONTACTS_DETAIL_ID = "+p_recID+" ";
			p_obj_UserData.pbl_stc_rst_executeQuery(Query);			
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="+Query);
			return true;			
		}
		else{
			m_pvt_str_Errors = "CP_TOTALUNITS Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^^");
			return false;
		}
	}	
	


	// ---- Submit CP-52, Compiere lines 4229-4394 ----
	public boolean pbl_bln_submitCP52(Cp52TrxDocument p_obj_UserData)
	{
		System.out.println("*******************************************");
		System.out.println("** 			Submit CP-52    	 **");
		System.out.println("*******************************************");

		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("cu_namecontacts_detail"))){
			m_pvt_str_Errors = "CP-52 Customer Detail Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;
		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_CATEGORY"))){
			m_pvt_str_Errors = "CP-52 CATEGORY Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;	
			//		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_WAPDAEMPLOYEE"))){
			//			m_pvt_str_Errors = "CP-52 CP_WAPDAEMPLOYEE Record Not Found !";
			//			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			//			return false;
		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_TOTALUNITS"))){
			m_pvt_str_Errors = "CP-52 TOTALUNITS Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;
		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_SUBSIDIES_ADJUSTEMENTS"))){
			m_pvt_str_Errors = "CP-52 SUBSIDIES_ADJUSTEMENTS Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;
		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_TRAN_PREAPPR"))){
			m_pvt_str_Errors = "CP-52 TRAN_PRE-APPROVED Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;
		}else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CP_BUTTONS"))){
			m_pvt_str_Errors = "CP-52 CP_BUTTONS Record Not Found !";
			System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
			return false;
		}else
		{
			// get data from Master Database
			String str_CustomerID = p_obj_UserData.pbl_str_getData("cu_namecontacts_detail","CUSTOMERID");


			//........ this code given by Sir Rehan...........AQ.............
            if (m_int_ou_id < 9001){
				if(!Cp52AccessControl.pbl_bln_isUserCanAccessCust(p_obj_UserData.getConnection(), Env.getAD_Org_ID(getCtx()), str_CustomerID))
				{
					m_pvt_str_Errors = "Access Denied for Customer ID = "+str_CustomerID;
					System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +"^^^^^^^^^^^^");
					return false;
				}
            }

			//............. end here Sir Rehan code..........AQ..........


			p_obj_UserData.pbl_bln_addNewTable("tbl_md_customers","Select * from tbl_md_customers where cust_id="+str_CustomerID);
			if (! (p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_md_customers")) )
			{
				m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID="+str_CustomerID;
				System.out.println("^^^^^^^^^^^^^^ "+m_pvt_str_Errors +" ^^^^^^^^^^^^^^^");
				return false;
			}else
			{
				try
				{

					String warn_msg = "";
					ArrayList<Integer> obj_lst_Warn = this.pbl_bln_ValidateCP52_Warning(p_obj_UserData);

					System.out.println("Warning Massages Size is  = " + obj_lst_Warn.size());

					if(obj_lst_Warn.size()!= 0)
					{

						for (int i=0;i<obj_lst_Warn.size();i++)
						{
							warn_msg += "\n" + Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(Integer.parseInt(obj_lst_Warn.get(i).toString()));
						}
						// was JOptionPane.showConfirmDialog(.., warn_msg, "Warning..........", YES_NO_OPTION); NO = abort
						if (!askWarning(warn_msg))
						{
							return false;
						}

					}
					int Ou_id= 0;

					String str_string1 = " SELECT UUSR_OU_ID_REF FROM TBL_USERS  WHERE UUSR_ID = "+m_User_ID +" AND " +
							" uusr_doc_id_ref = (select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = "+m_User_ID+")";
					try
					{
						Cp52TrxDocument cmdoc_doc= new Cp52TrxDocument(p_obj_UserData);
						cmdoc_doc.prt_vid_setQuery(str_string1);
						Ou_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));		
					}
					catch(Exception ex)
					{
						Ou_id = 0;
					}
					System.out.println("User Ou Id = == = " + Ou_id);

					System.out.println("{  ? = call FNC_SUBMIT_CP_52("+m_int_recID+","+m_User_ID+","+Ou_id+") }");
//
					String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_SUBMIT_CP_52("+m_int_recID+","+m_User_ID+","+Ou_id+") }");
   				    System.out.println("Return value  = " +str_return );

					if(str_return.equals("1"))
						return true;
					else if(str_return.equals("0"))
						return false;

					//Integer num = new Integer(Integer.parseInt(str_return));
					obj_ErrorList = new ArrayList<Integer>();
					obj_ErrorList.add(Integer.parseInt(str_return));
				}catch(Exception e){e.printStackTrace(); m_pvt_str_Errors = "Submit check failed: " + e; return false;} // Compiere: ignored here, then NullPointerException on obj_ErrorList

				if (0 == obj_ErrorList.size())
				{
					System.out.println("************ insert method is being called");
					//boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertCP52Data();
					//System.out.println("*********** insert method is called bln_InsertResult =="+bln_InsertResult);
					/*if (bln_InsertResult)
					{
						int int_TL_ID = 0;
						try
						{
							int_TL_ID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_namecontacts_detail","cu_namecontacts_detail_id"));
						}
						catch(Exception ex)
						{ 
							ex.printStackTrace(); 
						}
						bln_InsertResult = p_obj_UserData.pbl_bln_DelFromCP52(int_TL_ID);
					}*/
					return true;
				}
				else{
					//ArrayList<Integer> obj_lst_Warn = new ArrayList<Integer>();
					ArrayList<Integer> obj_lst_Rej = new ArrayList<Integer>();
					for (int i=0;i < obj_ErrorList.size();i++ )
					{
						/*	if (Cp52ErrorDescription.pbl_stc_getErrorState(Integer.parseInt(obj_ErrorList.get(i).toString())).equals("0"))
							obj_lst_Warn.add(obj_ErrorList.get(i));
						else	*/
						obj_lst_Rej.add(obj_ErrorList.get(i));
					}
					if (obj_lst_Rej.size()>0)
					{
						obj_ErrorList = obj_lst_Rej;
						return false;
					}
					/*for (int i=0;i<obj_lst_Warn.size();i++)
					{
						str_ErrorList += "\n" + Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(Integer.parseInt(obj_lst_Warn.get(i).toString()));
					}

					if (JOptionPane.showConfirmDialog(Env.getWindow(m_obj_pi.getWindowNo()),str_ErrorList ,"Warning..........",JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION )
					{
						boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertCP52Data();
						return bln_InsertResult;
					}*/
					obj_ErrorList = new ArrayList<Integer>();	
					return false;
				}			
			}//end else


		}//end else
	} // end submit CP-52


	// ---- Warning checks of Submit, Compiere lines 4399-4699 ----
	public ArrayList<Integer> pbl_bln_ValidateCP52_Warning(Cp52TrxDocument p_obj_UserData)
	{

		System.out.println("Enter In Validation Of Warnings ............. ");
		ArrayList<Integer> al_ErrorList = new ArrayList<Integer>();


		int int_Seasonal_Code = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_SEASONALCODE"));
		System.out.println("#############\t int_Seasonal_Code"+int_Seasonal_Code);
		int int_Conn_type = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_CONNECTIONTYPE"));
		System.out.println("#############\t int_Conn_type"+int_Conn_type);
		int int_IsGSTExempted = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_ISGSTEXEMPTED"));
		System.out.println("#############\t int_IsGSTExempted"+int_IsGSTExempted);

		int int_ED_code = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_ELECTRICITYDUTY"));
		System.out.println("#############\t int_ED_code"+int_ED_code);

		int int_Scc_id = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_SCC_ID_REF"));
		System.out.println("#############\t int_Scc_id"+int_Scc_id);

		int int_tariff = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_TRF_ID_REF"));
		System.out.println("#############\t int_tariff"+int_tariff);

		int int_IT_code = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_md_customers","CUST_INCOMETAXCODE"));
		System.out.println("#############\t int_IT_code"+int_IT_code);


		String Category="";
		double int_salesTax = 0; 
		double int_addational_sale_t = 0 ;  //// by Najib Ullah 
		double int_gst = 0;
		double int_ED = 0;
		double int_NJSurcharge = 0; 
		double int_meterRent = 0; 
		double int_gst_Subsidy = 0; 
		double int_serviceRent = 0; 
		double int_variableCharges = 0; 
		double int_fixedCharges = 0; 
		double int_LPFpanelty = 0; 
		double int_seasonalCharges = 0; 
		double int_WHITax = 0;
		double int_EITTax = 0;
		double int_FTax = 0;
		double int_LPSurcharge = 0; 
		double int_adj_amount = 0;
		double int_ParentLinkID = 0;

		double int_AdvIT=0;
		double int_STR=0;
		double int_ITSM=0;



		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST")!=null)
		{
			Category= p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST");
			System.out.println("#############\t Category"+Category); //  
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SALESTAX_adj")!=null)
		{
			int_salesTax = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SALESTAX_adj"));
			System.out.println("#############\t int_salesTax"+int_salesTax);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SALESTAX_adj")!=null)
		{
			int_addational_sale_t = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ADDITIONAL_SALES_TAX"));
			System.out.println("#############\t ADDITIONAL_SALES_TAX"+int_addational_sale_t);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","GST_adj")!=null)
		{
			int_gst = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","GST_adj"));
			System.out.println("#############\t int_gst"+int_gst);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","ELECTRICITY_DUTY_adj")!=null)
		{
			int_ED = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ELECTRICITY_DUTY_adj"));
			System.out.println("#############\t int_ED"+int_ED);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","NJSURCHARGE_adj")!=null)
		{
			int_NJSurcharge = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","NJSURCHARGE_adj"));
			System.out.println("#############\t int_NJSurcharge"+int_NJSurcharge);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","METER_RENT_adj")!=null)
		{
			int_meterRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","METER_RENT_adj"));
			System.out.println("#############\t int_meterRent"+int_meterRent);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","GSTSUBSIDY_adj")!=null)
		{
			int_gst_Subsidy = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","GSTSUBSIDY_adj"));
			System.out.println("#############\t int_gst_Subsidy"+int_gst_Subsidy);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SERVICE_RENT_adj")!=null)
		{
			int_serviceRent = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SERVICE_RENT_adj"));
			System.out.println("#############\t int_serviceRent"+int_serviceRent);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","VARIABLE_CHARGES_adj")!=null)
		{
			int_variableCharges = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","VARIABLE_CHARGES_adj"));
			System.out.println("#############\t int_variableCharges"+int_variableCharges);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","FIXED_CHARGES_adj")!=null)
		{
			int_fixedCharges = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","FIXED_CHARGES_adj"));
			System.out.println("#############\t int_fixedCharges"+int_fixedCharges);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPFPANELTY_adj")!=null)
		{
			int_LPFpanelty = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPFPANELTY_adj"));
			System.out.println("#############\t int_LPFpanelty"+int_LPFpanelty);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","SEASONAL_CHARGES_adj")!=null)
		{
			int_seasonalCharges = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","SEASONAL_CHARGES_adj"));
			System.out.println("#############\t int_seasonalCharges"+int_seasonalCharges);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","WHITAX_adj")!=null)
		{
			int_WHITax = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","WHITAX_adj"));
			System.out.println("#############\t int_WHITax"+int_WHITax);
		}


		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","EITTAX_adj")!=null)
		{
			int_EITTax = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","EITTAX_adj"));
			System.out.println("#############\t int_EITTax"+int_EITTax);
		}


		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","F_Tax")!=null)
		{
			int_FTax = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","F_Tax"));
			System.out.println("#############\t int_FTax"+int_FTax);
		}			

		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPSURCHARGE_adj")!=null)
		{
			int_LPSurcharge = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","LPSURCHARGE_adj"));
			System.out.println("#############\t int_LPSurcharge"+int_LPSurcharge);
		}



		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","Adv_IT")!=null)
		{
			int_AdvIT = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ADV_IT"));
			System.out.println("#############\t int_AdvIT"+int_AdvIT);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","ST_RETAILER")!=null)
		{
			int_STR = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","ST_RETAILER"));
			System.out.println("#############\t int_STR"+int_STR);
		}
		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","IT_STEALMELTERS")!=null)
		{
			int_ITSM = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","IT_STEALMELTERS"));
			System.out.println("#############\t int_ITSM"+int_ITSM);
		}


		if (p_obj_UserData.pbl_str_getData("CP_CATEGORY","TOTAL_ADJUSTMENT")!=null)
		{
			int_adj_amount = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CATEGORY","TOTAL_ADJUSTMENT"));
			System.out.println("#############\t int_adj_amount"+int_adj_amount);
		}

		if(!Category.equals("P")){
			if (int_WHITax!=0 && int_ED!=0 && (int_meterRent == 0 && int_serviceRent == 0 && int_fixedCharges == 0 && int_LPSurcharge == 0))
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5504));
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5504);
				al_ErrorList.add(5504);
			}
		}

		if (int_Conn_type==1 && int_LPFpanelty!=0)
		{
			System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5516));
			str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5516);
			al_ErrorList.add(5516);
		}

		if (int_variableCharges==0)
		{
			System.out.println(" NNNNNNNNN \n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5517));
			str_ErrorList += " \n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5517);
			al_ErrorList.add(5517);
		}

		if (int_Seasonal_Code==0 && int_seasonalCharges!=0)
		{
			System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5518));
			str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5518);
			al_ErrorList.add(5518);
		}

		if (int_IsGSTExempted==1 && int_gst!=0)
		{
			System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5519));
			str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5519);
			al_ErrorList.add(5519);
		}

		if (Category.equals("B") || Category.equals("R") || Category.equals("W"))
		{
			if ((int_ED_code==1 || int_ED_code==6) && int_ED==0) //For Category B,R,W
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5501));
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5501);
				al_ErrorList.add(5501);
			}	

			if (!((int_tariff==4 || int_tariff==7 || int_tariff==8 || int_tariff==10 || int_tariff==11|| int_tariff==14 || int_tariff==13 || int_tariff==16 || int_tariff==17 || int_tariff==36 || int_tariff==37) || ((int_ED==1 || int_ED==6 || int_Scc_id==83) && int_IT_code==0)) && int_WHITax!=0)//SCC Code 1106(ID=83) //For Category B,R,W
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5502));
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5502);
				al_ErrorList.add(5502);
			}

			if (int_Scc_id==112 && int_gst!=0) //For Category B,R,W
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5503));
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5503);
				al_ErrorList.add(5503);
			}

			if ((int_ED_code==0 || int_ED_code==5) && int_ED!=0)
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5513)); //For Category B,R,W
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5513);
				al_ErrorList.add(5513);
			}
		}

		int int_Cust_ID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_namecontacts_detail","CUSTOMERID"));

		int adjustmentMonth = 0 ;
		double NoofMonths = 0 ;
		if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS")!=null)
		{
			NoofMonths = Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","NOOFMONTHS"));
			System.out.println("#############\t NoofMonths"+NoofMonths);
		}
		if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","BILLING_MONTH")!=null)
		{
			adjustmentMonth = Integer.parseInt(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","BILLING_MONTH"));
			System.out.println("#############\t adjustmentMonth"+adjustmentMonth);
		}
		int unitsAdjusted = 0;
		if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED")!=null)
		{
			unitsAdjusted = Integer.parseInt(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","TOTAL_UNIT_ADJUSTED"));
			System.out.println("#############\t\t unitsAdjusted===="+unitsAdjusted);
		}
		int unitsCharged = 0;
		if (p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED")!=null)
		{
			unitsCharged = Integer.parseInt(p_obj_UserData.pbl_str_getData("CP_TOTALUNITS","UNITS_CHARGED"));
			System.out.println("#############\t\t unitsAdjusted===="+unitsAdjusted);
		}

		double tobecharged = 0 , previousMR = 0;
		while (p_obj_UserData.pbl_bln_isNextRowAvailable("CP_CURRENTMETER"))
		{						
			if (p_obj_UserData.pbl_str_getData("CP_CURRENTMETER","PREVIOUSMR")!=null)
			{
				previousMR= Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CURRENTMETER","PREVIOUSMR"));
				System.out.println("#############\t\t previousMR===="+previousMR);
			}

			if (p_obj_UserData.pbl_str_getData("CP_CURRENTMETER","TOBECHANGEDMR")!=null)
			{
				tobecharged= Double.parseDouble(p_obj_UserData.pbl_str_getData("CP_CURRENTMETER","TOBECHANGEDMR"));
				System.out.println("#############\t\t tobecharged===="+tobecharged);
			}
		}



		if (Category.equals("A"))
		{	

			if (NoofMonths==1 && tobecharged < previousMR)
			{
				System.out.println("\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5520));
				str_ErrorList += "\n"+Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(5520);
				al_ErrorList.add(5520);
			}
		}





		return al_ErrorList;


	}

}
