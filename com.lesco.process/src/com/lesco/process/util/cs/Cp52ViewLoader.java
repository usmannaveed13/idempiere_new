package com.lesco.process.util.cs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;

/**
 * Port of Compiere <code>pbl_cls_CP_ViewDetails.pbl_bln_LoadCP52FromDoc_Data</code> (E:\cs, called by
 * <code>pbl_cls_CP52_DataEntry.pbl_int_ViewDetail / pbl_int_Edit</code> from the Customer Services Queue buttons
 * View Detail 1000451 and Edit Transaction 1000849).
 * <p>
 * Like Compiere it does NOT look up an existing CU_NAMECONTACTS_DETAIL record: on every call it takes a NEW id
 * (Oracle sequence CU_NAMECONTACTS_DETAIL_SEQ) and rebuilds the CP-52 form of the queue document from the stored
 * *_DATAENTRY tables of the document version (TBL_BILLINGDETAIL_DATAENTRY, TBL_BILLEDCOMPONENTS_DATAENTRY,
 * TBL_CUSTOMERBILLADJ_DATAENTRY, TBL_MRDETAIL_DATAENTRY, TBL_MRMETERDETAIL_DATAENTRY, TBL_UNITADJUSTED, ...) into
 * CU_NAMECONTACTS_DETAIL, CU_NAMECONTACTS_METERS, CP_CONSUMPTION_HISTORY, CP_CATEGORY, CP_WAPDAEMPLOYEE, CP_TOTALUNITS,
 * CP_CURRENTMETERINFO, CP_TOTALUNITS_CHARGED, CP_SUBSIDIES_ADJUSTEMENTS, CP_TRAN_PREAPPR and CP_BUTTONS. The window is then
 * opened on that new id (1000743 "CP-52(RO)" for View Detail, 1000731 for Edit Transaction).
 * <p>
 * The statement text and all numeric logic of the Compiere method are kept (generated 1:1 from the Compiere source, see the
 * conversion notes in D:\lesco_fixes\cp52_viewdetail_port_report.md). Differences:
 * <ul>
 * <li>IDs: {@link Cp52Form#nextId(String)} = Oracle sequence TABLE_SEQ (what DB.getNextID did for these tables); a missing sequence is an error.</li>
 * <li>One transaction: any error (statement failure, missing row, exception) rolls everything back and is reported as an
 * {@link AdempiereException}; Compiere's "return false" checks became clear messages, nothing is swallowed.</li>
 * <li>Compiere's pbl_bln_DelCP52 (deletes by the brand new id: no-ops) is not run; Compiere consumed one extra sequence value there.</li>
 * <li>A document without customer stops with an error (Compiere continued with customer 0 and failed later with a NullPointerException).</li>
 * </ul>
 */
public class Cp52ViewLoader extends Cp52Document {

	private static final CLogger log = CLogger.getCLogger(Cp52ViewLoader.class);

	/** was RecordID: the new CU_NAMECONTACTS_DETAIL_ID */
	public int recordId = 0;

	/**
	 * Rebuild the CP-52 record of a queue document in ONE transaction.
	 * @param docId DOC_ID of TBL_DOC_INDEX_DATAENTRY (CS_QUEUE.DOC_ID)
	 * @return the new CU_NAMECONTACTS_DETAIL_ID (the key the window is opened on)
	 * @throws AdempiereException nothing was saved
	 */
	public static int load(int docId) {
		Cp52ViewLoader loader = new Cp52ViewLoader();
		boolean ok = false;
		String error = null;
		try {
			if (!loader.startTransaction())
				throw new AdempiereException("the transaction could not be started. " + nvl(loader.getLastError()));
			ok = loader.loadCP52FromDocData(docId);
			if (!ok)
				error = loader.getLastError();
			else if (!loader.commitTransaction()) {
				ok = false;
				error = "commit failed. " + nvl(loader.getLastError());
			}
		} catch (AdempiereException e) {
			ok = false;
			error = e.getMessage();
			log.log(Level.SEVERE, "CP-52 view detail failed for document " + docId, e);
		} catch (Exception e) {
			ok = false;
			error = e.getMessage() != null ? e.getMessage() : e.toString();
			log.log(Level.SEVERE, "CP-52 view detail failed for document " + docId, e);
		} finally {
			loader.closeTables();
			if (!ok)
				loader.rollbackTransaction(); // never leave partial data
		}
		if (!ok)
			throw new AdempiereException("CP-52 detail of document " + docId + " could not be built, nothing was saved. " + nvl(error));
		return loader.recordId;
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}

	private static AdempiereException fail(String msg) {
		return new AdempiereException(msg);
	}

	/** was pbl_cls_DBChecks.getDescription: first column of the first row as text, "" when none */
	private static String getDescription(String sql) {
		Cp52Document doc = new Cp52Document();
		doc.setQuery(sql);
		String v = doc.executeQuery(1);
		return v == null ? "" : v;
	}

	/** was pvt_MakeQueryValue */
	private static String makeQueryValue(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v + "'";
	}

	/** was Cp52Form.nextId = DB.getNextID(ctx, TABLE, null) -> Oracle sequence TABLE_SEQ */
	private static int nextId(String sequence) {
		return Cp52Form.nextId(sequence);
	}

	/** was pbl_bln_LoadCP52FromDoc_Data(doc, p_int_CP_Doc_ID, 0) */
	private boolean loadCP52FromDocData(int docId) throws Exception {

	
	log.fine("@@@@@@@@@@@@@@\t Entered in  @ pbl_bln_LoadCP52FromDoc @");
	
	int int_NAME_CONTACTS_DETAIL_ID = nextId("CU_NAMECONTACTS_DETAIL_SEQ");//getIntFromSelectQuery(str_q);
	int p_int_CustID =0;
	int int_ConnectionType = 0,int_TrfCode=0,int_SccCode=0 , int_cta_id_Ref = 0  , int_b_id_Ref = 0;
	recordId = int_NAME_CONTACTS_DETAIL_ID;
	String query="select DOCE_CUST_ID_REF from TBL_DOC_ENTITIES_DATAENTRY where DOCE_DOC_ID_REF="+docId+"";
	if (!addNewTable("tbl_cust",query))
		throw fail("The customer of document " + docId + " could not be read (TBL_DOC_ENTITIES_DATAENTRY query failed).");
		
	if (isNextRowAvailable("tbl_cust"))
	{
		p_int_CustID=Integer.parseInt(getData("tbl_cust","DOCE_CUST_ID_REF"));
		log.fine(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>> CP-52"+p_int_CustID);
	}
	if (p_int_CustID <= 0)
		throw fail("Document " + docId + " has no customer in TBL_DOC_ENTITIES_DATAENTRY.");
	
	int int_CURRENT_VERSION = getIntFromSelectQuery("select doc_currentversion from TBL_DOC_INDEX_DATAENTRY where doc_id="+docId);
//	String str_EXECUTIONDATE= getDescription("select doc_executiondate from tbl_doc_index where doc_id="+docId);
	String str_Auth_Name= getDescription("select DOC_PREAPPROVEDREFNO from TBL_DOC_INDEX_DATAENTRY where doc_id="+docId);
	String str_STATUS 		= getDescription("select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from TBL_DOC_INDEX_DATAENTRY where doc_id="+docId+")");
	log.fine("!!!!!!!!!@@@@@@@************************@@@@@@@\t @str_STATUS @"+str_STATUS);
//	int int_CUST_ID 		= getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref="+docId);
	////////////////***********************/////////////////////////
	
//	cls_ComponentsContainer obj_container = new cls_ComponentsContainer();
//	cls_ComponentReader obj_reader = new cls_ComponentReader(p_int_CustID,1);
//	obj_container = obj_reader.pbl_obj_getComponentContainer();
	
	String query_cust = "select CUST_CONNECTIONTYPE,Trf_CODE,SCC_CODE ,  NVL(CUST_CTA_ID_rEF , 0) AS  CUST_CTA_ID_rEF from tbl_md_customers  inner join tbl_md_tariffs on trf_id = cust_trf_id_ref inner join tbl_md_standardclasscodes  on  scc_id = cust_scc_id_ref where CUST_ID = "+p_int_CustID+"";
	log.fine("Query  :"+query_cust);
	{
		java.sql.Statement stm = null;
		java.sql.ResultSet rs = null;
		try {
			stm = org.compiere.util.DB.createStatement();
			rs = stm.executeQuery(query_cust);
			if (rs.next())
			{
				int_ConnectionType=   Integer.parseInt(rs.getString(1));
				int_TrfCode       =   Integer.parseInt(rs.getString(2));
				int_SccCode       =   Integer.parseInt(rs.getString(3));
				int_cta_id_Ref    =   Integer.parseInt(rs.getString(4));
				// Compiere then did int_b_id_Ref = Integer.parseInt(rs.getString(5)): the query has only 4 columns, so that line always threw
				// (and the exception was swallowed by its catch) and int_b_id_Ref stayed 0. Kept: int_b_id_Ref is 0 in the inserts.
			}
		} catch (Exception e) {
			throw new AdempiereException("CP-52: connection type / tariff / class code of customer " + p_int_CustID + " could not be read: " + e.getMessage(), e);
		} finally {
			org.compiere.util.DB.close(rs, stm);
		}
	}

	////////////////***********************/////////////////////////		
	//************ Customer Detailss
	ArrayList<String> al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID,int_NAME_CONTACTS_DETAIL_ID);
	
	log.fine("@@@@@@@@@@@@@@\t @al_CustDetails  is updated@@"+al_CustDetails);
	//*********  History Entries  *******
	//ArrayList al_HistoryQuery = new pbl_cls_MUHistory().pbl_al_showHistory(p_int_CustID,int_NAME_CONTACTS_DETAIL_ID);
	
	//log.fine("@@@@@@@@@@@@@@\t @al_HistoryQuery  is updated@"+al_HistoryQuery);
	//***********************************
	
	/*String str_Criteria = "select * from tbl_customer where ucust_doc_id_ref="+docId+" and ucust_version="+int_CURRENT_VERSION;
	if( !(addNewTable("tbl_customer",str_Criteria)) ){
		log.fine("TBL_Customer Table could not be added in Document.....");
		return false;
	}
	if (! (isNextRowAvailable("tbl_customer")) ){
		log.fine("TBL_Customer record Not Found in DataBase.....");
		return false;
	}*/		
	//*** tbl_BillingDetail
	 
	String  str_ADJNOTE_NO = "" , str_DETECTION_CATEGORY = "" , str_ADJ_DATE = "" , str_ADJNOTE_NO_check ="" ;
	String str_Criteria = "select TBL_BILLINGDETAIL_DATAENTRY.* ,nvl(UBILLD_ADJNOTE_NO,0) as UBILLD_ADJNOTE_NO_check from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF="+docId+" and UBILLD_VERSION="+int_CURRENT_VERSION;
	if( !(addNewTable("tbl_BillingDetail",str_Criteria)) ){
		log.fine("tbl_BillingDetail Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_BILLINGDETAIL_DATAENTRY of document " + docId + " could not be read.");
	}
	if ((isNextRowAvailable("tbl_BillingDetail")) ){
		log.fine("tbl_BillingDetail record Not Found in DataBase.. 1...");
		
		str_ADJNOTE_NO           = getData("tbl_BillingDetail","UBILLD_ADJNOTE_NO");
		str_ADJNOTE_NO_check             = getData("tbl_BillingDetail","UBILLD_ADJNOTE_NO_check");
	    str_ADJ_DATE             = getData("tbl_BillingDetail","UBILLD_ADJ_DATE");
		     
	 log.fine("checking str_ADJNOTE_NO no   testing Najib ..2..... "+str_ADJNOTE_NO) ;
	 log.fine("checking str_ADJ_DATE no   testing Najib ....2... "+str_ADJ_DATE) ;
		
	} else  throw fail("TBL_BILLINGDETAIL_DATAENTRY has no row for document " + docId + " version " + int_CURRENT_VERSION + ".");
	//*** tbl_BilledComponents
	str_Criteria = "select * from TBL_BILLEDCOMPONENTS_DATAENTRY where UBILLC_UBILLD_ID_REF=(select UBILLD_ID from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF="+docId+" and UBILLD_VERSION="+int_CURRENT_VERSION+") and (UBILLC_CHARGESTYPE=1 or UBILLC_CHARGESTYPE=33 or UBILLC_CHARGESTYPE=34)";
	if( !(addNewTable("tbl_BilledComponents",str_Criteria)) ){
		log.fine("tbl_BilledComponents Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_BILLEDCOMPONENTS_DATAENTRY (charges) of document " + docId + " could not be read.");
	}
	str_Criteria = "select * from TBL_BILLEDCOMPONENTS_DATAENTRY where UBILLC_UBILLD_ID_REF=(select UBILLD_ID from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF="+docId+" and UBILLD_VERSION="+int_CURRENT_VERSION+") and UBILLC_CHARGESTYPE=31 ";
	if( !(addNewTable("tbl_BilledComponents_fpa",str_Criteria)) ){
		log.fine("tbl_BilledComponents_fpa Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_BILLEDCOMPONENTS_DATAENTRY (fpa) of document " + docId + " could not be read.");
	}
	
	
	//*** tbl_BilledComponents_WE
	str_Criteria = "select * from TBL_BILLEDCOMPONENTS_DATAENTRY where UBILLC_UBILLD_ID_REF=(select UBILLD_ID from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF="+docId+" and UBILLD_VERSION="+int_CURRENT_VERSION+") and UBILLC_CHARGESTYPE=-1";
	if( !(addNewTable("tbl_BilledComponents_WE",str_Criteria)) ){
		log.fine("tbl_BilledComponents_WE Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_BILLEDCOMPONENTS_DATAENTRY (WE) of document " + docId + " could not be read.");
	}
	//*** tbl_CustomerBillAdjustment
	str_Criteria = "select * from TBL_CUSTOMERBILLADJ_DATAENTRY where UCBILLA_DOC_ID_REF="+docId+" and UCBILLA_VERSION="+int_CURRENT_VERSION;
	if( !(addNewTable("tbl_CustomerBillAdjustment",str_Criteria)) ){
		log.fine("tbl_CustomerBillAdjustment Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_CUSTOMERBILLADJ_DATAENTRY of document " + docId + " could not be read.");
	}
	if (! (isNextRowAvailable("tbl_CustomerBillAdjustment")) ){
		log.fine("tbl_CustomerBillAdjustment record Not Found in DataBase.....");
		throw fail("TBL_CUSTOMERBILLADJ_DATAENTRY has no row for document " + docId + " version " + int_CURRENT_VERSION + ".");
	}
	//*** TBL_MRDetail
	str_Criteria = "select * from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION;
	if( !(addNewTable("TBL_MRDetail",str_Criteria)) ){
		log.fine("TBL_MRDetail Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_MRDETAIL_DATAENTRY of document " + docId + " could not be read.");
	}
	//*** TBL_MRMeterDetail
	
	str_Criteria = "select * from TBL_MRMETERDETAIL_DATAENTRY where UMRMD_UMRD_ID_REF=(select UMRD_ID from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION+")";
	if( !(addNewTable("TBL_MRMeterDetail",str_Criteria)) ){
		log.fine("TBL_MRMeterDetail Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_MRMETERDETAIL_DATAENTRY of document " + docId + " could not be read.");
	}
	
//	SELECT * fROM TBL_UNITADJUSTED WHERE UC_DOC_ID_REF = 343434 AND UC_VERSION = 3
	
	
			
	
	
//  String 	adj_note_No = "select * from TBL_ADJUSTMENTNOTENO    where ADJ_DOC_ID_REF = ="+docId ;
//            
//  p_obj_UserData.prt_vid_setQuery(adj_note_No);
//    String str_adjno = p_obj_UserData.pbl_bln_executeQuery(1) ;
//  
 
//	String Query="select UBILLC_COMPVALUE from tbl_BilledComponents where UBILLC_UBILLD_ID_REF=(select UBILLD_ID from tbl_BillingDetail where UBILLD_DOC_ID_REF="+docId+" and UBILLD_VERSION="+int_CURRENT_VERSION+") and UBILLC_CHARGESTYPE=1";		
//	int lps = getIntFromSelectQuery(Query);
//	lps = lps * -1;
	//***********  CP_CONSUMPTION_HISTORY  ********
	
 
	
	ArrayList<String> al_conHistory_Quries = new ArrayList<String>();
	String str_ch_InsertQuery = "";
			
	// Compiere pbl_cls_BillHistory stub: its query is SELECT * FROM DUAL, so every month is units 0, bill 0.0, payment 0.0, month null (text 'null')
	if (true)
	{
		for (int i=0; i< 12; i++)
		{
			int int_CP_CONSUMPTION_HISTORY_ID = nextId("CP_CONSUMPTION_HISTORY_SEQ");
			
			int Units = 0;
			log.fine("@@@@@@@@@@@@@@@@@\tUnits = "+Units);
			double Bill = 0.0;
			log.fine("@@@@@@@@@@@@@@@@@\tBill = "+Bill);
			double Payment = 0.0;
			log.fine("@@@@@@@@@@@@@@@@@\tPayment = "+Payment);
			String Month = null;
			log.fine("@@@@@@@@@@@@@@@@@\tMonth = "+Month);

		//**************************
		str_ch_InsertQuery = "insert into CP_CONSUMPTION_HISTORY("+
				"CU_NAMECONTACTS_DETAIL_ID,"+
				"CP_CONSUMPTION_HISTORY_ID,"+
				"MONTH,"+
				"UNITS,"+
				"BILL,"+
				"PAYMENT,"+
				"AD_CLIENT_ID,"+                                  
				"AD_ORG_ID,"+
				"ISACTIVE,"+
				"CREATED,"+                                        
				"UPDATED,"+                                            
				"CREATEDBY,"+                                         
				"UPDATEDBY) values("+
				int_NAME_CONTACTS_DETAIL_ID + "," +
				int_CP_CONSUMPTION_HISTORY_ID + ",'" +
				Month + "'," +
				Units + "," +
				Bill + "," +
				Payment + "," +
				"0,0,'Y',sysdate,sysdate,0,0)";
				
		al_conHistory_Quries.add(str_ch_InsertQuery);
		log.fine("@@@@@@@@@@@@@@\t @str_ch_InsertQuery  is updated@"+str_ch_InsertQuery);
		}//end for
		
	}//end if
	
	//***********  CP_CATEGORY  ********		
	int int_CP_CATEGORY_ID = nextId("CP_CATEGORY_SEQ");
	HashMap<String, String> record = new HashMap<String, String>();
	HashMap<String, Double> record_adj = new HashMap<String, Double>();
	HashMap<String, Double> record_adj_WE = new HashMap<String, Double>();
	HashMap<String, Double> record_adj_fpa = new HashMap<String, Double>();
	
	addNewTable("tbl_md_customerbillcomponents","SELECT * FROM tbl_md_customerbillcomponents WHERE cbc_cust_id_ref="+p_int_CustID+" and cbc_type=1");
	while ( isNextRowAvailable("tbl_md_customerbillcomponents") ) 
	{
		String comp_id=getData("tbl_md_customerbillcomponents","CBC_BC_ID_REF");
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_id ="+comp_id);
		String comp_value=getData("tbl_md_customerbillcomponents","CBC_BILLINGCOMPONENTAMOUNT");
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_value ="+comp_value);
		record.put(comp_id,comp_value);
		log.fine("___________________ value at 6 ="+record.get(comp_id)); 
	}//end while
	
	while ( isNextRowAvailable("tbl_BilledComponents") ) 
	{
		String comp_id=getData("tbl_BilledComponents","UBILLC_BC_ID_REF");
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_id ="+comp_id);
		double comp_value=Double.parseDouble(getData("tbl_BilledComponents","UBILLC_COMPVALUE"));
//		comp_value = comp_value * -1;
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%%\t\tcomp_value ="+comp_value);
		record_adj.put(comp_id,comp_value);
		log.fine("@@@@@@@@@@@@@@@@@ value at 6 in record_adj="+record_adj.get(comp_id)); 
	}//end while

	log.fine("@@@@@@@@@@@@@@@@@ value at 6 ="+record.get(new String("6")));
	log.fine("@@@@@@@@@@@@@@@@@ Size ="+record.size());

	
	/////////////////////////////////////////////////////////////////////////////////////////
	////BY: AHMAD SHEERAZ
	////DATED: 06-09-13
	////UPDATE: ADD EITTax Adjustment field similar to WithHolding income tax field
	/////////////////////////////////////////////////////////////////////////////////////////		
	
	double total_adj=0;
	double subsidyTotal=0;
	double salesTax=0;
	double  addational_saleTax = 0;
	double gst=0;
	double EITTax=0;
	double FTax=0;
	double electrictyDuty=0;
	double NJSurcharge=0;
	double meterRent=0;
	double gstSubsidy=0;
	double serviceRent=0;
	double virableCharges=0;
	double fixedCharges=0;
	double lpfPanelty=0;
	double seasonalCharges=0;
	double WHITax=0;
	double lpSurcharge=0;
	double variable=0;
	double fedral_agri=0;
	double provincial_agri=0;
//	double Agri_TOD_Relief=0;
	double EQ_Sur = 0;
	double adv_it = 0 ; 
	double st_retailer = 0 ;
	double it_stealmelters = 0;
	
	double dssur = 0;
	double uofsur = 0;
	
	double fcsur = 0;
	double trsur = 0;
	
	double dbl_tarffSub = 0;
	double dbl_fixSub = 0;
	double dbl_GSTSub = 0;
//	------------------------- adding new component
	
	double dbl_PAEDS =0 ;
	double dbl_PANJS =0 ;
	double dbl_PAEQS =0 ;
	double dbl_PAFCS =0 ;
	double dbl_PATRS =0 ;
	double dbl_ISP_2019 =0 ;
	double dbl_IDTR =0 ;
	double dbl_ZRIR_Var =0 ;
	double dbl_ZRIR_Fix =0 ;
	double dbl_ZRIR_Sea =0 ;
	double dbl_ZRIR_NJS =0 ;
	double dbl_ZRIR_FC =0 ;
	
	double dbl_ZRIR_AQTA1 =0 ;
	double dbl_ZRIR_AQTA2 =0 ;
	double dbl_ZRIR_AQTA3 =0 ;
	double dbl_ISP2_TARIFF_DIFF =0 ; 
	double dbl_ISP2_RELIEF =0 ;
	
	double dbl_ISP2_DISCOUNT=0 ;
	double dbl_ISP2_AQTA3 =0 ;
	double dbl_ISP2_AQTA4 =0 ;
	double dbl_ISP2_AQTA5 =0 ;
	double dbl_ISP2_AQTA7 =0 ;
	
	double dbl_ZRIR_AQTA4 =0 ;
	double dbl_ZRIR_AQTA5 =0 ;
	double dbl_ZRIR_AQTA7 =0 ;
	double dbl_ZRIR_ADMC =0 ;
	
	double total_subsidy =0 ;
	double dbl_AQTA = 0 ;
	double dbl_AQTA2 = 0 ;
	double dbl_AQTA3 = 0 ;
	double dbl_AQTA4 = 0 ;
	double dbl_AQTA5 = 0 ;
	double dbl_AQTA7 = 0 ;
	double dbl_ADMC = 0 ;
	double 	dbl_UMPL_VAR = 0 ;
	double 	dbl_UMPL_AQTA = 0 ;
	double 	dbl_UMPL_AQTA7 = 0 ;
	double   dbl_PMREL22 = 0;
	

	double   dbl_WDI25_VAR = 0 ;
	double   dbl_WDI25_FCSUR = 0 ;
	double   dbl_WDI25_AQTA = 0 ;
	
	double  douFPA_ETAX = 0 ;
	double  douFPA_GST = 0 ;
	double  douFPA_VC = 0 ;
	double  douFPA_ED = 0 ;
	double  douFPA_FTAX = 0 ;
	double douFPA_RSTAX =0 ;
	double  douFPA_IT = 0 ;
	double  douFPA_AITAX = 0 ;
	double total_adjFPA = 0;
	double cmp_Relief = 0 ;
	
	
	
	
	if (record_adj.get(new String("48"))!=null)
	{
		dbl_PAEDS=Double.parseDouble(record_adj.get(new String("48")).toString());
	}
	if (record_adj.get(new String("49"))!=null)
	{
		dbl_PANJS=Double.parseDouble(record_adj.get(new String("49")).toString());
	}
	if (record_adj.get(new String("50"))!=null)
	{
		dbl_PAEQS=Double.parseDouble(record_adj.get(new String("50")).toString());
	}
	if (record_adj.get(new String("51"))!=null)
	{
		dbl_PAFCS=Double.parseDouble(record_adj.get(new String("51")).toString());
	}
	if (record_adj.get(new String("52"))!=null)
	{
		dbl_PATRS=Double.parseDouble(record_adj.get(new String("52")).toString());
	}
	if (record_adj.get(new String("53"))!=null)
	{
		dbl_ISP_2019=Double.parseDouble(record_adj.get(new String("53")).toString());
		dbl_ISP_2019 = -dbl_ISP_2019 ;
	}
	if (record_adj.get(new String("54"))!=null)
	{
		dbl_IDTR=Double.parseDouble(record_adj.get(new String("54")).toString());
		dbl_IDTR = -dbl_IDTR ;
	}
	if (record_adj.get(new String("55"))!=null)
	{
		dbl_ZRIR_Var=Double.parseDouble(record_adj.get(new String("55")).toString());
		dbl_ZRIR_Var =-dbl_ZRIR_Var ;
	}
	if (record_adj.get(new String("56"))!=null)
	{
		dbl_ZRIR_Fix=Double.parseDouble(record_adj.get(new String("56")).toString());
		dbl_ZRIR_Fix = -dbl_ZRIR_Fix ;
	}
	if (record_adj.get(new String("57"))!=null)
	{
		dbl_ZRIR_Sea=Double.parseDouble(record_adj.get(new String("57")).toString());
		dbl_ZRIR_Sea = -dbl_ZRIR_Sea ;
	}
	if (record_adj.get(new String("58"))!=null)
	{
		dbl_ZRIR_NJS=Double.parseDouble(record_adj.get(new String("58")).toString());
		dbl_ZRIR_NJS = -dbl_ZRIR_NJS ;
	}
	if (record_adj.get(new String("59"))!=null)
	{
		dbl_ZRIR_FC=Double.parseDouble(record_adj.get(new String("59")).toString());
		dbl_ZRIR_FC = -dbl_ZRIR_FC ;
	}
	
	if (record_adj.get(new String("75"))!=null)
	{
		dbl_ZRIR_AQTA1=Double.parseDouble(record_adj.get(new String("75")).toString());
		dbl_ZRIR_AQTA1 = -dbl_ZRIR_AQTA1 ;
	}
	if (record_adj.get(new String("76"))!=null)
	{
		dbl_ZRIR_AQTA2=Double.parseDouble(record_adj.get(new String("76")).toString());
		dbl_ZRIR_AQTA2 = -dbl_ZRIR_AQTA2 ;
	}
	if (record_adj.get(new String("77"))!=null)
	{
		dbl_ZRIR_ADMC=Double.parseDouble(record_adj.get(new String("77")).toString());
		dbl_ZRIR_ADMC = -dbl_ZRIR_ADMC ;
	}
	
	if (record_adj.get(new String("78"))!=null)
	{
		dbl_ZRIR_AQTA3=Double.parseDouble(record_adj.get(new String("78")).toString());
		dbl_ZRIR_AQTA3 = -dbl_ZRIR_AQTA3 ;
	}
	// --- adding new comps
	if (record_adj.get(new String("81"))!=null)
	{
		dbl_ISP2_TARIFF_DIFF = Double.parseDouble(record_adj.get(new String("81")).toString());
		dbl_ISP2_TARIFF_DIFF = -dbl_ISP2_TARIFF_DIFF ;
	}
	if (record_adj.get(new String("82"))!=null)
	{
		dbl_ISP2_RELIEF = Double.parseDouble(record_adj.get(new String("82")).toString());
		dbl_ISP2_RELIEF = -dbl_ISP2_RELIEF ;
	}
	
	if (record_adj.get(new String("95"))!=null)
	{
		dbl_PMREL22  = Double.parseDouble(record_adj.get(new String("95")).toString());
		dbl_PMREL22 = -dbl_PMREL22  ;
	}
	
	if (record_adj.get(new String("96"))!=null)
	{
		dbl_WDI25_VAR =Double.parseDouble(record_adj.get(new String("96")).toString());
		dbl_WDI25_VAR  = -dbl_WDI25_VAR  ;
	}	
	if (record_adj.get(new String("97"))!=null)
	{
		dbl_WDI25_FCSUR =Double.parseDouble(record_adj.get(new String("97")).toString());
		dbl_WDI25_FCSUR  = -dbl_WDI25_FCSUR  ;
	}	
	if (record_adj.get(new String("98"))!=null)
	{
		dbl_WDI25_AQTA =Double.parseDouble(record_adj.get(new String("98")).toString());
		dbl_WDI25_AQTA  = -dbl_WDI25_AQTA  ;
	}	

	
	if (record_adj.get(new String("89"))!=null)
	{
		dbl_UMPL_VAR = Double.parseDouble(record_adj.get(new String("89")).toString());
//		dbl_UMPL_VAR = -dbl_UMPL_VAR ;
	}
	if (record_adj.get(new String("90"))!=null)
	{
		dbl_UMPL_AQTA = Double.parseDouble(record_adj.get(new String("90")).toString());
//		dbl_UMPL_AQTA = -dbl_UMPL_AQTA ;
	}
	
	
	if (record_adj.get(new String("83"))!=null)
	{
		dbl_ISP2_DISCOUNT = Double.parseDouble(record_adj.get(new String("83")).toString());
		dbl_ISP2_DISCOUNT = -dbl_ISP2_DISCOUNT ;
	}
	if (record_adj.get(new String("84"))!=null)
	{
		dbl_ISP2_AQTA3 = Double.parseDouble(record_adj.get(new String("84")).toString());
		dbl_ISP2_AQTA3 = -dbl_ISP2_AQTA3 ;
	}
	if (record_adj.get(new String("85"))!=null)
	{
		dbl_ISP2_AQTA4 = Double.parseDouble(record_adj.get(new String("85")).toString());
		dbl_ISP2_AQTA4 = -dbl_ISP2_AQTA4 ;
	}
	if (record_adj.get(new String("88"))!=null)
	{
		dbl_ISP2_AQTA5 = Double.parseDouble(record_adj.get(new String("88")).toString());
		dbl_ISP2_AQTA5 = -dbl_ISP2_AQTA5 ;
	}
	if (record_adj.get(new String("93"))!=null)
	{
		dbl_ISP2_AQTA7 = Double.parseDouble(record_adj.get(new String("93")).toString());
		dbl_ISP2_AQTA7 = -dbl_ISP2_AQTA7 ;
	}
	
	
	// --- adding new comps  end 
	if (record_adj.get(new String("80"))!=null)
	{
		dbl_ZRIR_AQTA4=Double.parseDouble(record_adj.get(new String("80")).toString());
		dbl_ZRIR_AQTA4 = -dbl_ZRIR_AQTA4 ;
	}
	if (record_adj.get(new String("87"))!=null)
	{
		dbl_ZRIR_AQTA5=Double.parseDouble(record_adj.get(new String("87")).toString());
		dbl_ZRIR_AQTA5 = -dbl_ZRIR_AQTA5 ;
	}
	if (record_adj.get(new String("92"))!=null)
	{
		dbl_ZRIR_AQTA7=Double.parseDouble(record_adj.get(new String("92")).toString());
		dbl_ZRIR_AQTA7 = -dbl_ZRIR_AQTA7 ;
	}
	
	////// end new component addation here 
	if (record_adj.get(new String("20"))!=null)
	{
		salesTax=Double.parseDouble(record_adj.get(new String("20")).toString());
	}
	if (record_adj.get(new String("6"))!=null)
	{
		gst=Double.parseDouble(record_adj.get(new String("6")).toString());
	}
	
	if (record_adj.get(new String("34"))!=null)
	{
		EITTax=Double.parseDouble(record_adj.get(new String("34")).toString());
	}	
	
	if (record_adj.get(new String("35"))!=null)
	{
		FTax=Double.parseDouble(record_adj.get(new String("35")).toString());
	}	
	
	if (record_adj.get(new String("4"))!=null)
	{
		electrictyDuty=Double.parseDouble(record_adj.get(new String("4")).toString());
	}
	if (record_adj.get(new String("18"))!=null)
	{
		NJSurcharge=Double.parseDouble(record_adj.get(new String("18")).toString());
	}
	if (record_adj.get(new String("1"))!=null)
	{
		meterRent=Double.parseDouble(record_adj.get(new String("1")).toString());
	}
	if (record_adj.get(new String("8"))!=null)
	{
		gstSubsidy=Double.parseDouble(record_adj.get(new String("8")).toString());	
	}
	if (record_adj.get(new String("2"))!=null)
	{
		serviceRent=Double.parseDouble(record_adj.get(new String("2")).toString());
	}
	if (record_adj.get(new String("14"))!=null)
	{
		virableCharges=Double.parseDouble(record_adj.get(new String("14")).toString());
	}
	if (record_adj.get(new String("10"))!=null)
	{
		fixedCharges=Double.parseDouble(record_adj.get(new String("10")).toString());
	}
	if (record_adj.get(new String("11"))!=null)
	{
		lpfPanelty=Double.parseDouble(record_adj.get(new String("11")).toString());
	}
	if (record_adj.get(new String("24"))!=null)
	{
		seasonalCharges=Double.parseDouble(record_adj.get(new String("24")).toString());
	}
	if (record_adj.get(new String("3"))!=null)
	{
		WHITax=Double.parseDouble(record_adj.get(new String("3")).toString());
	}
	if (record_adj.get(new String("9"))!=null)
	{
		lpSurcharge=Double.parseDouble(record_adj.get(new String("9")).toString());
	}
	if (record_adj.get(new String("7"))!=null)
	{
		variable=Double.parseDouble(record_adj.get(new String("7")).toString());
	}
	if (record_adj.get(new String("29"))!=null)
	{
		fedral_agri=Double.parseDouble(record_adj.get(new String("29")).toString());
	}
	if (record_adj.get(new String("16"))!=null)
	{
		provincial_agri=Double.parseDouble(record_adj.get(new String("16")).toString());
	}
	if (record_adj.get(new String("27"))!=null)
	{
//		Agri_TOD_Relief=Double.parseDouble(record_adj.get(new String("27")).toString());
	}
	if (record_adj.get(new String("32"))!=null)
	{
		EQ_Sur=Double.parseDouble(record_adj.get(new String("32")).toString());
	}
	//..........by AQ....................
	if (record_adj.get(new String("36"))!=null)
	{
		adv_it=Double.parseDouble(record_adj.get(new String("36")).toString());
	}
	if (record_adj.get(new String("37"))!=null)
	{
		st_retailer=Double.parseDouble(record_adj.get(new String("37")).toString());
	}
	if (record_adj.get(new String("38"))!=null)
	{
		it_stealmelters=Double.parseDouble(record_adj.get(new String("38")).toString());
	}
	if (record_adj.get(new String("39"))!=null)
	{
		dssur=Double.parseDouble(record_adj.get(new String("39")).toString());
	}
	if (record_adj.get(new String("40"))!=null)
	{
		uofsur=Double.parseDouble(record_adj.get(new String("40")).toString());
	}
	// added here by aq 7/2/2015
	if (record_adj.get(new String("41"))!=null)
	{
		fcsur=Double.parseDouble(record_adj.get(new String("41")).toString());
	}
	if (record_adj.get(new String("42"))!=null)
	{
		trsur=Double.parseDouble(record_adj.get(new String("42")).toString());
	}
	//..........end here by AQ...............
	if (record_adj.get(new String("43"))!=null)
	{
		dbl_tarffSub = Double.parseDouble(record_adj.get(new String("43")).toString());
	}
	if (record_adj.get(new String("44"))!=null)
	{
		dbl_fixSub = Double.parseDouble(record_adj.get(new String("44")).toString());
	}
	if (record_adj.get(new String("45"))!=null)
	{
		dbl_GSTSub = Double.parseDouble(record_adj.get(new String("45")).toString());
	}
	
	if (record_adj.get(new String("47"))!=null)
	{
		addational_saleTax = Double.parseDouble(record_adj.get(new String("47")).toString());
	}
	if (record_adj.get(new String("70"))!=null)
	{
		dbl_AQTA = Double.parseDouble(record_adj.get(new String("70")).toString());
	}
	if (record_adj.get(new String("71"))!=null)
	{
		dbl_AQTA2 = Double.parseDouble(record_adj.get(new String("71")).toString());
	}
	if (record_adj.get(new String("74"))!=null)
	{
		dbl_AQTA3 = Double.parseDouble(record_adj.get(new String("74")).toString());
	}
	if (record_adj.get(new String("79"))!=null)
	{
		dbl_AQTA4 = Double.parseDouble(record_adj.get(new String("79")).toString());
	}
	if (record_adj.get(new String("86"))!=null)
	{
		dbl_AQTA5 = Double.parseDouble(record_adj.get(new String("86")).toString());
	}
	if (record_adj.get(new String("91"))!=null)
	{
		dbl_AQTA7 = Double.parseDouble(record_adj.get(new String("91")).toString());
	}
	
	if (record_adj.get(new String("72"))!=null)
	{
		dbl_ADMC = Double.parseDouble(record_adj.get(new String("72")).toString());
	}
	if (record_adj.get(new String("16"))!=null)
	{
		cmp_Relief = Double.parseDouble(record_adj.get(new String("16")).toString());
	}
	
	
	
//	HashMap<String, Double> record_adj_fpa = new HashMap<String, Double>();
	while ( isNextRowAvailable("tbl_BilledComponents_fpa") ) 
	{
		String comp_id=getData("tbl_BilledComponents_fpa","UBILLC_BC_ID_REF");
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_id ="+comp_id);
		double comp_value=Double.parseDouble(getData("tbl_BilledComponents_fpa","UBILLC_COMPVALUE"));
//		comp_value = comp_value * -1;
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%%\t\tcomp_value ="+comp_value);
		record_adj_fpa.put(comp_id,comp_value);
		log.fine("@@@@@@@@@@@@@@@@@ value at 6 in record_adj="+record_adj.get(comp_id)); 
	}//end while
	

  
//	double total_adjFPA = 0;
 
   if (record_adj_fpa.get(new String("3"))!=null)
	{
	   douFPA_IT = Double.parseDouble(record_adj_fpa.get(new String("3")).toString());
	}
   if (record_adj_fpa.get(new String("4"))!=null)
	{
		douFPA_ED = Double.parseDouble(record_adj_fpa.get(new String("4")).toString());
	}
	
	if (record_adj_fpa.get(new String("6"))!=null)
	{
		douFPA_GST = Double.parseDouble(record_adj_fpa.get(new String("6")).toString());
	}
	
	if (record_adj_fpa.get(new String("14"))!=null)
	{
		douFPA_VC = Double.parseDouble(record_adj_fpa.get(new String("14")).toString());
	}
	
	if (record_adj_fpa.get(new String("34"))!=null)
	{
		douFPA_ETAX = Double.parseDouble(record_adj_fpa.get(new String("34")).toString());
	}
	
	if (record_adj_fpa.get(new String("35"))!=null)
	{
		douFPA_FTAX = Double.parseDouble(record_adj_fpa.get(new String("35")).toString());
	}
	
	if (record_adj_fpa.get(new String("36"))!=null)
	{
		douFPA_AITAX = Double.parseDouble(record_adj_fpa.get(new String("36")).toString());
	}
	if (record_adj_fpa.get(new String("37"))!=null)
	{
		douFPA_RSTAX = Double.parseDouble(record_adj_fpa.get(new String("37")).toString());
	}
	
//	V_FPA_IT = 3 , V_FPA_ED = 4 , V_FPA_GST = 6 , V_FPA_VC = 14 , V_FPA_ETAX = 34 , V_FPA_FTAX = 35 , V_FPA_AITAX = 36  ,V_FPA_STR = 37
	
	log.fine("dbl_WDI25_VAR ^^^^^^^^^^^^^ is "+dbl_WDI25_VAR);
	log.fine("dbl_WDI25_FCSUR ^^^^^^^^^^^^^ is "+dbl_WDI25_FCSUR);
	log.fine("dbl_WDI25_AQTA ^^^^^^^^^^^^^ is "+dbl_WDI25_AQTA);
	log.fine("virableCharges ^^^^^^^^^^^^^1 is "+virableCharges);
	
	
	
	virableCharges = virableCharges	- dbl_WDI25_VAR-dbl_WDI25_FCSUR-dbl_WDI25_AQTA;
	
//	virableCharges = virableCharges - dbl_WDI25_VAR ; 
	
	log.fine("virableCharges ^^^^^^^^^^^^^2 is "+virableCharges);
	
	log.fine("str_ADJNOTE_NO_check ^^^^^^^^^^^^^2 is "+str_ADJNOTE_NO_check);
	
	
	
	
	total_adj= salesTax+gst+electrictyDuty+NJSurcharge+meterRent+gstSubsidy+serviceRent+virableCharges+fixedCharges+
			lpfPanelty+seasonalCharges+WHITax+lpSurcharge+EQ_Sur+EITTax+FTax + adv_it + st_retailer +
			it_stealmelters+ dssur + uofsur + fcsur + trsur+addational_saleTax+dbl_AQTA+dbl_AQTA2+dbl_AQTA3+dbl_AQTA4+dbl_ADMC+dbl_AQTA5+dbl_AQTA7
			+dbl_UMPL_AQTA+dbl_UMPL_VAR+dbl_UMPL_AQTA7+cmp_Relief
			;
	
//			+douFPA_IT+douFPA_ED+douFPA_GST+douFPA_VC+douFPA_ETAX+douFPA_FTAX+douFPA_AITAX+douFPA_RSTAX; 
	total_adjFPA  = douFPA_IT+douFPA_ED+douFPA_GST+douFPA_VC+douFPA_ETAX+douFPA_FTAX+douFPA_AITAX+douFPA_RSTAX; 
	
	String str_cecking = " "+salesTax +" + "+gst+" + "+electrictyDuty+" + "+NJSurcharge+" + "+meterRent+" + "+gstSubsidy+" + "+serviceRent+" + "+virableCharges+" + "+fixedCharges+"  "
			+" 	 + "+lpfPanelty+" + "+seasonalCharges+" + "+WHITax+" + "+lpSurcharge+" + "+EQ_Sur+" + "+EITTax+" + "+FTax +" + "+ adv_it +" + "+ st_retailer+"  "
			+" 	 + "+it_stealmelters+" + "+ dssur +" + "+ uofsur +" + "+ fcsur +" + "+ trsur+" + "+addational_saleTax+" + "+dbl_AQTA+" + "+dbl_AQTA2+" + "+dbl_AQTA3+" + "+dbl_AQTA4+" + "+dbl_ADMC+" + "+dbl_AQTA5+" + "+dbl_AQTA7+"  "                      
			+" 	 + "+dbl_UMPL_AQTA+" + "+dbl_UMPL_VAR+" "
	        +" 	 + "+douFPA_IT+" + "+douFPA_ED+" + "+douFPA_GST+" + "+douFPA_VC+" + "+douFPA_ETAX+" + "+douFPA_FTAX+" + "+douFPA_AITAX+" + "+douFPA_RSTAX+" + "          ;
	
	log.fine(" --------------******   str_cecking = "+str_cecking) ;
	log.fine(" --------------******   total_adj = "+total_adj) ;

	
	
	subsidyTotal=fedral_agri+provincial_agri;
	total_subsidy = dbl_ISP_2019+dbl_ZRIR_Var+ dbl_ZRIR_Fix+dbl_ZRIR_Sea+dbl_ZRIR_NJS+dbl_ZRIR_FC+dbl_ZRIR_AQTA1+dbl_ZRIR_AQTA2+
			dbl_ZRIR_ADMC+dbl_ZRIR_AQTA3+dbl_ZRIR_AQTA4+dbl_ZRIR_AQTA5+dbl_ZRIR_AQTA7+ dbl_ISP2_TARIFF_DIFF +dbl_ISP2_RELIEF+ dbl_ISP2_DISCOUNT+ 
			dbl_ISP2_AQTA3+ dbl_ISP2_AQTA4 + dbl_ISP2_AQTA5+dbl_ISP2_AQTA7+dbl_PMREL22+cmp_Relief
			+ dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA;
//			+dbl_UMPL_AQTA+dbl_UMPL_VAR ;
	log.fine("  Testing Com sum total subsidy total_subsidy = "+total_subsidy) ;

	//************************** 
	String str_InsertQuery2 = "" ;
// if(!str_ADJNOTE_NO.equals(null) || !str_ADJNOTE_NO.equals(0)  || !str_ADJNOTE_NO.equals("")  || !str_ADJNOTE_NO.equals(" ")){
	if(!(str_ADJNOTE_NO_check.equals("0"))){
	 str_InsertQuery2 = "insert into CP_CATEGORY("+ 
	// adding new component    --REBATE
//			"ISP_2019,"+
            "ADJ_NOTE_NO,"+
            "ADJ_DATE   ,"+ 
             

            
            "REBATE,"+
            "AQTA,"+
            "AQTA2,"+
            "AQTA3,"+
            "AQTA4,"+
            "AQTA5,"+
            "AQTA7,"+
            "ADMC,"+
			"Inetr_Disco_Trf_R,"+
			"ZRIR_VAR,"+
			"ZRIR_FIX,"+
			"ZRIR_SEASIONAL,"+
			"ZRIR_NJS,"+
			"ZRIR_FC,"+
			"ZRIR_AQTA1,"+
			"ZRIR_AQTA2,"+
			"ZRIR_ADMC,"+
			"ZRIR_AQTA3,"+
			"ZRIR_AQTA4,"+
			"ZRIR_AQTA5,"+
			"ZRIR_AQTA7,"+
			"ISP2_TARIFF_DIFF,"+
			"ISP2_RELIEF,"+			
			"PMREL22,"+
			
			"WDI25_VAR,"+
			"WDI25_FCSUR,"+
			"WDI25_AQTA,"+
			
			"ISP2_DISCOUNT,"+
			"ISP2_AQTA3,"+
			"ISP2_AQTA4 ,"+
			"ISP2_AQTA5 ,"+
			"ISP2_AQTA7 ,"+    
			"UMPL_VAR ,"+
			"UMPL_AQTA ,"+
			"UMPL_AQTA7 ,"+
			
   // New component end here
			"CU_NAMECONTACTS_DETAIL_ID,"+
			"CP_CATEGORY_ID,"+
			"CATEGORY_LIST,"+
			"CONNECTION_TYPE,"+
			"TARIFF_CODE,"+
			"SCC_CODE,"+

			"SALESTAX_ADJ,"+
			"GST_ADJ,"+
			"EITTAX_ADJ,"+
			"F_TAX,"+
			"ELECTRICITY_DUTY_ADJ,"+
			"NJSURCHARGE_ADJ,"+
			"METER_RENT_ADJ,"+
			"GSTSUBSIDY_ADJ,"+
			"SERVICE_RENT_ADJ,"+
			"VARIABLE_CHARGES_ADJ,"+
			"FIXED_CHARGES_ADJ,"+
			"LPFPANELTY_ADJ,"+
			"SEASONAL_CHARGES_ADJ,"+
			"WHITAX_ADJ,"+
			"LPSURCHARGE_ADJ,"+
			"EQ_SURCHARGE,"+
			"VARIABLE_ADJ,"+

			"ADV_IT , "+
			"ST_RETAILER , "+
			"IT_STEALMELTERS , "+
			" DSSUR , "+
			" UOFSUR , "+
			" FCSUR , "+
			" TRSUR , "+
			" AGR_TARIFF_SUBSIDY , "+
			" AGR_FIXCHARGE_SUBSIDY , "+
			" AGR_GST_SUBSIDY , "+
			" ADDITIONAL_SALES_TAX ," +
			"TOTAL_ADJUSTMENT,"+
			"EMPTY,"+
			"AD_CLIENT_ID,"+                                  
			"AD_ORG_ID,"+
			"ISACTIVE,"+
			"CREATED,"+                                        
			"UPDATED,"+                                            
			"CREATEDBY,"+                                         
			"UPDATEDBY," +
			 "FPA_IT ," +
             "FPA_ED ," +
			 "FPA_GST ," +
			 "FPA_VC," +
			 "FPA_ETAX," +
			 "FPA_FTAX," +
			 "FPA_AITAX," +
			 "FPA_STR , " +
			 "FPA_TOTAL , FPA_BILL_ADJ_TOTAL"+
			") values("+    			
			"nvl('"+str_ADJNOTE_NO +"',NULL),"+
			"TO_DATE('"+str_ADJ_DATE +"','YYYY-MM-DD'),"+
"case when "+cmp_Relief+" <> 0 then "+cmp_Relief+" else  nvl("+dbl_ISP_2019+",0) END,"+
			"nvl("+dbl_AQTA+",0),"+
			"nvl("+dbl_AQTA2+",0),"+
			"nvl("+dbl_AQTA3+",0),"+
			"nvl("+dbl_AQTA4+",0),"+
			"nvl("+dbl_AQTA5+",0)  ,"+
			"nvl("+dbl_AQTA7+",0) - nvl("+dbl_WDI25_AQTA+",0) ,"+
			"nvl("+dbl_ADMC+",0),"+
			"nvl("+dbl_IDTR+",0),"+
			"nvl("+dbl_ZRIR_Var+",0),"+
			"nvl("+dbl_ZRIR_Fix+",0),"+
			"nvl("+dbl_ZRIR_Sea+",0),"+
			"nvl("+dbl_ZRIR_NJS+",0),"+
			"nvl("+dbl_ZRIR_FC+",0),"+
			"nvl("+dbl_ZRIR_AQTA1+",0),"+
			"nvl("+dbl_ZRIR_AQTA2+",0),"+
			"nvl("+dbl_ZRIR_ADMC+",0),"+
			"nvl("+dbl_ZRIR_AQTA3+",0),"+			
			"nvl("+dbl_ZRIR_AQTA4+",0),"+
			"nvl("+dbl_ZRIR_AQTA5+",0),"+
			"nvl("+dbl_ZRIR_AQTA7+",0),"+
			"nvl("+dbl_ISP2_TARIFF_DIFF +",0),"+
			"nvl("+dbl_ISP2_RELIEF+",0),"+
			"nvl("+dbl_PMREL22 +",0),"+
			
			"nvl("+dbl_WDI25_VAR +",0),"+
			"nvl("+dbl_WDI25_FCSUR +",0),"+
			"nvl("+dbl_WDI25_AQTA +",0),"+
			
			"nvl("+dbl_ISP2_DISCOUNT+",0),"+
			"nvl("+dbl_ISP2_AQTA3+",0),"+
			"nvl("+dbl_ISP2_AQTA4+",0),"+
			"nvl("+dbl_ISP2_AQTA5+",0),"+
			"nvl("+dbl_ISP2_AQTA7+",0),"+
			"nvl("+dbl_UMPL_VAR+",0),"+
			"nvl("+dbl_UMPL_AQTA+",0),"+
			"nvl("+dbl_UMPL_AQTA7+",0),"+
			
			int_NAME_CONTACTS_DETAIL_ID + "," +
			int_CP_CATEGORY_ID + ","+
			makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_CATAGORY")) + "," +
			int_ConnectionType + ","+
			int_TrfCode +","+
			int_SccCode +","+
//			"nvl("+record.get(new String("20"))+",0),"+
//			"nvl("+record.get(new String("6"))+",0),"+
//			"nvl("+record.get(new String("4"))+",0),"+
//			"nvl("+record.get(new String("18"))+",0),"+
//			"nvl("+record.get(new String("1"))+",0),"+
//			"nvl("+record.get(new String("8"))+",0),"+
//			"nvl("+record.get(new String("2"))+",0),"+
//			"nvl("+record.get(new String("14"))+",0),"+
//			"nvl("+record.get(new String("10"))+",0),"+
//			"nvl("+record.get(new String("11"))+",0),"+
//			"nvl("+record.get(new String("24"))+",0),"+
//			"nvl("+record.get(new String("3"))+",0),"+
//			"nvl("+record.get(new String("9"))+",0),"+
//			"nvl("+record.get(new String("7"))+",0),"+
			"nvl("+record_adj.get(new String("20"))+",0),"+
			"nvl("+record_adj.get(new String("6"))+",0),"+
			"nvl("+record_adj.get(new String("34"))+",0),"+
			"nvl("+record_adj.get(new String("35"))+",0),"+
			"nvl("+record_adj.get(new String("4"))+",0),"+
			"nvl("+record_adj.get(new String("18"))+",0),"+
			"nvl("+record_adj.get(new String("1"))+",0),"+
			"nvl("+record_adj.get(new String("8"))+",0),"+
			"nvl("+record_adj.get(new String("2"))+",0),"+
//			"nvl("+record_adj.get(new String("14"))+",0),"+
			"nvl("+record_adj.get(new String("14"))+",0) - nvl("+dbl_WDI25_VAR+",0)  ,"+
			
//dbl_WDI25_VAR-dbl_WDI25_FCSUR-dbl_WDI25_AQTA
			
			
			"nvl("+record_adj.get(new String("10"))+",0),"+
			"nvl("+record_adj.get(new String("11"))+",0),"+
			"nvl("+record_adj.get(new String("24"))+",0),"+
			"nvl("+record_adj.get(new String("3"))+",0),"+
			"nvl("+record_adj.get(new String("9"))+",0),"+
			"nvl("+record_adj.get(new String("32"))+",0),"+
//			lps+","+
			"nvl("+record_adj.get(new String("7"))+",0),"+
			"nvl("+record_adj.get(new String("36"))+",0),"+
			"nvl("+record_adj.get(new String("37"))+",0),"+
			"nvl("+record_adj.get(new String("38"))+",0),"+
			"nvl("+record_adj.get(new String("39"))+",0),"+
			"nvl("+record_adj.get(new String("40"))+",0),"+
//			"nvl("+record_adj.get(new String("41"))+",0),"+
			"nvl("+record_adj.get(new String("41"))+",0)- nvl("+dbl_WDI25_FCSUR+",0),"+
			"nvl("+record_adj.get(new String("42"))+",0),"+
			"nvl("+record_adj.get(new String("43"))+",0),"+
			"nvl("+record_adj.get(new String("44"))+",0),"+
			"nvl("+record_adj.get(new String("45"))+",0),"+
			"nvl("+record_adj.get(new String("47"))+",0),"+
//			"nvl("+record.get(new String("20"))+",0) - nvl("+record_adj.get(new String("20"))+",0),"+
//			"nvl("+record.get(new String("6"))+",0) - nvl("+record_adj.get(new String("6"))+",0),"+
//			"nvl("+record.get(new String("4"))+",0) - nvl("+record_adj.get(new String("4"))+",0),"+
//			"nvl("+record.get(new String("18"))+",0) - nvl("+record_adj.get(new String("18"))+",0),"+
//			"nvl("+record.get(new String("1"))+",0) - nvl("+record_adj.get(new String("1"))+",0),"+
//			"nvl("+record.get(new String("8"))+",0) - nvl("+record_adj.get(new String("8"))+",0),"+
//			"nvl("+record.get(new String("2"))+",0) - nvl("+record_adj.get(new String("2"))+",0),"+
//			"nvl("+record.get(new String("14"))+",0) - nvl("+record_adj.get(new String("14"))+",0),"+
//			"nvl("+record.get(new String("10"))+",0) - nvl("+record_adj.get(new String("10"))+",0),"+
//			"nvl("+record.get(new String("11"))+",0) - nvl("+record_adj.get(new String("11"))+",0),"+
//			"nvl("+record.get(new String("24"))+",0) - nvl("+record_adj.get(new String("24"))+",0),"+
//			"nvl("+record.get(new String("3"))+",0) - nvl("+record_adj.get(new String("3"))+",0),"+
//			"nvl("+record.get(new String("9"))+",0) - "+lps+","+
//			"nvl("+record.get(new String("7"))+",0) - nvl("+record_adj.get(new String("7"))+",0),"+
			 total_adj+","+
//			variable+","+ 
             total_subsidy+","+
			"0,0,'Y',sysdate,sysdate,0,0 , " +
			"nvl("+douFPA_IT+",0),"+
			"nvl("+douFPA_ED +",0),"+
			"nvl("+douFPA_GST+",0),"+
			"nvl("+douFPA_VC +",0),"+
			"nvl("+douFPA_ETAX  +",0),"+
			"nvl("+douFPA_FTAX+",0),"+ 
			"nvl("+douFPA_AITAX+",0),"+ 
			"nvl("+douFPA_RSTAX+",0),"+ 
			"nvl("+total_adjFPA+",0) ,"+ 
			"nvl("+total_adjFPA+",0)+nvl("+total_adj+",0)"+ 
			
			")";
	}else 
		 str_InsertQuery2 = "insert into CP_CATEGORY("+ 
					// adding new component    --REBATE
//							"ISP_2019,"+
				            "REBATE,"+
				            "AQTA,"+
				            "AQTA2,"+
				            "AQTA3,"+
				            "AQTA4,"+
				            "AQTA5,"+
				            "AQTA7,"+
				            "ADMC,"+
							"Inetr_Disco_Trf_R,"+
							"ZRIR_VAR,"+
							"ZRIR_FIX,"+
							"ZRIR_SEASIONAL,"+
							"ZRIR_NJS,"+
							"ZRIR_FC,"+
							"ZRIR_AQTA1,"+
							"ZRIR_AQTA2,"+
							"ZRIR_ADMC,"+
							"ZRIR_AQTA3,"+
							"ZRIR_AQTA4,"+
							"ZRIR_AQTA5,"+
							"ZRIR_AQTA7,"+
							"ISP2_TARIFF_DIFF,"+
							"ISP2_RELIEF,"+
							"PMREL22,"+
							

							"WDI25_VAR,"+
							"WDI25_FCSUR,"+
							"WDI25_AQTA,"+

							"ISP2_DISCOUNT,"+
							"ISP2_AQTA3,"+
							"ISP2_AQTA4 ,"+
							"ISP2_AQTA5 ,"+
							"ISP2_AQTA7 ,"+
							"UMPL_AQTA ,"+
							"UMPL_AQTA7 ,"+
							"UMPL_VAR ,"+							
    						"CU_NAMECONTACTS_DETAIL_ID,"+
							"CP_CATEGORY_ID,"+
							"CATEGORY_LIST,"+
							"CONNECTION_TYPE,"+
							"TARIFF_CODE,"+
							"SCC_CODE,"+

							"SALESTAX_ADJ,"+
							"GST_ADJ,"+
							"EITTAX_ADJ,"+
							"F_TAX,"+
							"ELECTRICITY_DUTY_ADJ,"+
							"NJSURCHARGE_ADJ,"+
							"METER_RENT_ADJ,"+
							"GSTSUBSIDY_ADJ,"+
							"SERVICE_RENT_ADJ,"+
							"VARIABLE_CHARGES_ADJ,"+
							"FIXED_CHARGES_ADJ,"+
							"LPFPANELTY_ADJ,"+
							"SEASONAL_CHARGES_ADJ,"+
							"WHITAX_ADJ,"+
							"LPSURCHARGE_ADJ,"+
							"EQ_SURCHARGE,"+
							"VARIABLE_ADJ,"+

							"ADV_IT , "+
							"ST_RETAILER , "+
							"IT_STEALMELTERS , "+
							" DSSUR , "+
							" UOFSUR , "+
							" FCSUR , "+
							" TRSUR , "+
							" AGR_TARIFF_SUBSIDY , "+
							" AGR_FIXCHARGE_SUBSIDY , "+
							" AGR_GST_SUBSIDY , "+
							" ADDITIONAL_SALES_TAX ," +
							"TOTAL_ADJUSTMENT,"+
							"EMPTY,"+
							"AD_CLIENT_ID,"+                                  
							"AD_ORG_ID,"+
							"ISACTIVE,"+
							"CREATED,"+                                        
							"UPDATED,"+                                            
							"CREATEDBY,"+                                         
							"UPDATEDBY," +
							 "FPA_IT ," +
				             "FPA_ED ," +
							 "FPA_GST ," +
							 "FPA_VC," +
							 "FPA_ETAX," +
							 "FPA_FTAX," +
							 "FPA_AITAX," +
							 "FPA_STR , " +
							 "FPA_TOTAL, FPA_BILL_ADJ_TOTAL"+
							") values("+       
//							"nvl("+dbl_ISP_2019+",0),"+
							
                        "case when "+cmp_Relief+" <> 0 then "+cmp_Relief+" else  nvl("+dbl_ISP_2019+",0) END,"+
							
							"nvl("+dbl_AQTA+",0),"+
							"nvl("+dbl_AQTA2+",0),"+
							"nvl("+dbl_AQTA3+",0),"+
							"nvl("+dbl_AQTA4+",0),"+
							"nvl("+dbl_AQTA5+",0),"+
							"nvl("+dbl_AQTA7+",0) - nvl("+dbl_WDI25_AQTA+",0) ,"+
							"nvl("+dbl_ADMC+",0),"+
							"nvl("+dbl_IDTR+",0),"+
							"nvl("+dbl_ZRIR_Var+",0),"+
							"nvl("+dbl_ZRIR_Fix+",0),"+
							"nvl("+dbl_ZRIR_Sea+",0),"+
							"nvl("+dbl_ZRIR_NJS+",0),"+
							"nvl("+dbl_ZRIR_FC+",0),"+
							"nvl("+dbl_ZRIR_AQTA1+",0),"+
							"nvl("+dbl_ZRIR_AQTA2+",0),"+
							"nvl("+dbl_ZRIR_ADMC+",0),"+
							"nvl("+dbl_ZRIR_AQTA3+",0),"+
							"nvl("+dbl_ZRIR_AQTA4+",0),"+
							"nvl("+dbl_ZRIR_AQTA5+",0),"+
							"nvl("+dbl_ZRIR_AQTA7+",0),"+
							"nvl("+dbl_ISP2_TARIFF_DIFF +",0),"+
							"nvl("+dbl_ISP2_RELIEF+",0),"+							
							"nvl("+dbl_PMREL22 +",0),"+
							
							"nvl("+dbl_WDI25_VAR +",0),"+
							"nvl("+dbl_WDI25_FCSUR +",0),"+
							"nvl("+dbl_WDI25_AQTA +",0),"+
							
							"nvl("+dbl_ISP2_DISCOUNT+",0),"+
							"nvl("+dbl_ISP2_AQTA3+",0),"+
							"nvl("+dbl_ISP2_AQTA4+",0),"+
							"nvl("+dbl_ISP2_AQTA5+",0),"+
							"nvl("+dbl_ISP2_AQTA7+",0),"+
							"nvl("+dbl_UMPL_AQTA+",0),"+
							"nvl("+dbl_UMPL_AQTA7+",0),"+
							"nvl("+dbl_UMPL_VAR+",0),"+


							int_NAME_CONTACTS_DETAIL_ID + "," +
							int_CP_CATEGORY_ID + ","+
							makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_CATAGORY")) + "," +
							int_ConnectionType + ","+
							int_TrfCode +","+
							int_SccCode +","+
//							"nvl("+record.get(new String("20"))+",0),"+
//							"nvl("+record.get(new String("6"))+",0),"+
//							"nvl("+record.get(new String("4"))+",0),"+
//							"nvl("+record.get(new String("18"))+",0),"+
//							"nvl("+record.get(new String("1"))+",0),"+
//							"nvl("+record.get(new String("8"))+",0),"+
//							"nvl("+record.get(new String("2"))+",0),"+
//							"nvl("+record.get(new String("14"))+",0),"+
//							"nvl("+record.get(new String("10"))+",0),"+
//							"nvl("+record.get(new String("11"))+",0),"+
//							"nvl("+record.get(new String("24"))+",0),"+
//							"nvl("+record.get(new String("3"))+",0),"+
//							"nvl("+record.get(new String("9"))+",0),"+
//							"nvl("+record.get(new String("7"))+",0),"+
							"nvl("+record_adj.get(new String("20"))+",0),"+
							"nvl("+record_adj.get(new String("6"))+",0),"+
							"nvl("+record_adj.get(new String("34"))+",0),"+
							"nvl("+record_adj.get(new String("35"))+",0),"+
							"nvl("+record_adj.get(new String("4"))+",0),"+
							"nvl("+record_adj.get(new String("18"))+",0),"+
							"nvl("+record_adj.get(new String("1"))+",0),"+
							"nvl("+record_adj.get(new String("8"))+",0),"+
							"nvl("+record_adj.get(new String("2"))+",0),"+
//							"nvl("+record_adj.get(new String("14"))+",0),"+
                            "nvl("+record_adj.get(new String("14"))+",0) - nvl("+dbl_WDI25_VAR+",0)   ,"+
							"nvl("+record_adj.get(new String("10"))+",0),"+
							"nvl("+record_adj.get(new String("11"))+",0),"+
							"nvl("+record_adj.get(new String("24"))+",0),"+
							"nvl("+record_adj.get(new String("3"))+",0),"+
							"nvl("+record_adj.get(new String("9"))+",0),"+
							"nvl("+record_adj.get(new String("32"))+",0),"+
//							lps+","+
							"nvl("+record_adj.get(new String("7"))+",0),"+
							"nvl("+record_adj.get(new String("36"))+",0),"+
							"nvl("+record_adj.get(new String("37"))+",0),"+
							"nvl("+record_adj.get(new String("38"))+",0),"+
							"nvl("+record_adj.get(new String("39"))+",0),"+
							"nvl("+record_adj.get(new String("40"))+",0),"+
//							"nvl("+record_adj.get(new String("41"))+",0),"+
							"nvl("+record_adj.get(new String("41"))+",0)- nvl("+dbl_WDI25_FCSUR+",0),"+
							"nvl("+record_adj.get(new String("42"))+",0),"+
							"nvl("+record_adj.get(new String("43"))+",0),"+
							"nvl("+record_adj.get(new String("44"))+",0),"+
							"nvl("+record_adj.get(new String("45"))+",0),"+
							"nvl("+record_adj.get(new String("47"))+",0),"+
//							"nvl("+record.get(new String("20"))+",0) - nvl("+record_adj.get(new String("20"))+",0),"+
//							"nvl("+record.get(new String("6"))+",0) - nvl("+record_adj.get(new String("6"))+",0),"+
//							"nvl("+record.get(new String("4"))+",0) - nvl("+record_adj.get(new String("4"))+",0),"+
//							"nvl("+record.get(new String("18"))+",0) - nvl("+record_adj.get(new String("18"))+",0),"+
//							"nvl("+record.get(new String("1"))+",0) - nvl("+record_adj.get(new String("1"))+",0),"+
//							"nvl("+record.get(new String("8"))+",0) - nvl("+record_adj.get(new String("8"))+",0),"+
//							"nvl("+record.get(new String("2"))+",0) - nvl("+record_adj.get(new String("2"))+",0),"+
//							"nvl("+record.get(new String("14"))+",0) - nvl("+record_adj.get(new String("14"))+",0),"+
//							"nvl("+record.get(new String("10"))+",0) - nvl("+record_adj.get(new String("10"))+",0),"+
//							"nvl("+record.get(new String("11"))+",0) - nvl("+record_adj.get(new String("11"))+",0),"+
//							"nvl("+record.get(new String("24"))+",0) - nvl("+record_adj.get(new String("24"))+",0),"+
//							"nvl("+record.get(new String("3"))+",0) - nvl("+record_adj.get(new String("3"))+",0),"+
//							"nvl("+record.get(new String("9"))+",0) - "+lps+","+
//							"nvl("+record.get(new String("7"))+",0) - nvl("+record_adj.get(new String("7"))+",0),"+
							total_adj+","+
//							variable+","+ 
				             total_subsidy+","+
							"0,0,'Y',sysdate,sysdate,0,0, " +
							"nvl("+douFPA_IT+",0),"+
							"nvl("+douFPA_ED +",0),"+
							"nvl("+douFPA_GST+",0),"+
							"nvl("+douFPA_VC +",0),"+
							"nvl("+douFPA_ETAX  +",0),"+
							"nvl("+douFPA_FTAX+",0),"+ 
							"nvl("+douFPA_AITAX+",0),"+ 
							"nvl("+douFPA_RSTAX+",0),"+ 
							"nvl("+total_adjFPA+",0),"+ 
			                "nvl("+total_adjFPA+",0)+nvl("+total_adj+",0)"+  
				             
							")";
	
	log.fine(" @@@@@@@@@@@@@@\t @str_InsertQuery2  is updated@"+str_InsertQuery2);
	
	////////////////////////////////////
	int int_CP_WAPDAEMPLOYEE_ID = nextId("CP_WAPDAEMPLOYEE_SEQ");
	
	while ( isNextRowAvailable("tbl_BilledComponents_WE") ) 
	{
		String comp_id=getData("tbl_BilledComponents_WE","UBILLC_BC_ID_REF");
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_id ="+comp_id);
		double comp_value=Double.parseDouble(getData("tbl_BilledComponents_WE","UBILLC_COMPVALUE"));
//		comp_value = comp_value * -1;
		log.fine("##########$$$$$$$$$$%%%%%%%%%%%%\t\tcomp_value ="+comp_value);
		record_adj_WE.put(comp_id,comp_value);
	
	}//end while
	
	double total_amount_WE=0;
	double gst_WE=0;
	double NJSurcharge_WE=0;
	double virableCharges_WE=0;
	double adv_it_WE=0;
	
	double dssur_credit = 0;
	double uofsur_credit = 0;
	
	double fcsur_credit = 0; // 41
	double trsur_credit = 0; // 42
	double dbl_WE_AQTA = 0 ;
	double dbl_WE_AQTA2 = 0 ;
	double dbl_WE_AQTA3 = 0 ;
	double dbl_WE_AQTA4 = 0 ;
	double dbl_WE_AQTA5 = 0 ;
	double dbl_WE_AQTA7 = 0 ;
	double dbl_WE_ADMC = 0 ;
	
	
	
	if (record_adj_WE.get(new String("6"))!=null)
	{
		gst_WE=Double.parseDouble(record_adj_WE.get(new String("6")).toString());
	}
	if (record_adj_WE.get(new String("18"))!=null)
	{
		NJSurcharge_WE=Double.parseDouble(record_adj_WE.get(new String("18")).toString());
	}
	if (record_adj_WE.get(new String("14"))!=null)
	{
		virableCharges_WE=Double.parseDouble(record_adj_WE.get(new String("14")).toString());
	}
	if (record_adj_WE.get(new String("36"))!=null)
	{
		adv_it_WE=Double.parseDouble(record_adj_WE.get(new String("36")).toString());
	}
	if (record_adj_WE.get(new String("39"))!=null)
	{
		dssur_credit=Double.parseDouble(record_adj_WE.get(new String("39")).toString());
	}
	if (record_adj_WE.get(new String("40"))!=null)
	{
		uofsur_credit=Double.parseDouble(record_adj_WE.get(new String("40")).toString());
	}
	
	if (record_adj_WE.get(new String("41"))!=null)
	{
		fcsur_credit=Double.parseDouble(record_adj_WE.get(new String("41")).toString());
	}
	if (record_adj_WE.get(new String("42"))!=null)
	{
		trsur_credit=Double.parseDouble(record_adj_WE.get(new String("42")).toString());
	}
	//  Adding AQTA for wapda emp 
	if (record_adj_WE.get(new String("70"))!=null)
	{
		dbl_WE_AQTA=Double.parseDouble(record_adj_WE.get(new String("70")).toString());
	}
	if (record_adj_WE.get(new String("71"))!=null)
	{
		dbl_WE_AQTA2=Double.parseDouble(record_adj_WE.get(new String("71")).toString());
	}
	if (record_adj_WE.get(new String("74"))!=null)
	{
		dbl_WE_AQTA3=Double.parseDouble(record_adj_WE.get(new String("74")).toString());
	}
	if (record_adj_WE.get(new String("79"))!=null)
	{
		dbl_WE_AQTA4=Double.parseDouble(record_adj_WE.get(new String("79")).toString());
	}
	if (record_adj_WE.get(new String("86"))!=null)
	{
		dbl_WE_AQTA5=Double.parseDouble(record_adj_WE.get(new String("86")).toString());
	}
	if (record_adj_WE.get(new String("91"))!=null)
	{
		dbl_WE_AQTA7=Double.parseDouble(record_adj_WE.get(new String("91")).toString());
	}
	if (record_adj_WE.get(new String("72"))!=null)
	{
		dbl_WE_ADMC=Double.parseDouble(record_adj_WE.get(new String("72")).toString());
	}
	total_amount_WE=gst_WE+NJSurcharge_WE+virableCharges_WE+adv_it_WE+dssur_credit+uofsur_credit +fcsur_credit + trsur_credit + dbl_WE_AQTA+dbl_WE_AQTA2+dbl_WE_AQTA3+dbl_WE_AQTA4+dbl_WE_AQTA5+dbl_WE_AQTA7+dbl_WE_ADMC;	 
	//**************************
	String str_InsertQuery_WE = "insert into CP_WAPDAEMPLOYEE("+
			"CU_NAMECONTACTS_DETAIL_ID,"+
			"WE_AQTA,"+
			"WE_AQTA2,"+
			"WE_AQTA3,"+
			"WE_AQTA4,"+
			"WE_AQTA5,"+
			"WE_AQTA7,"+
			"WE_ADMC,"+
			"CP_WAPDAEMPLOYEE_ID,"+
			"OFFICE_CODE,"+
			"GST,"+
			"NJS," + 
			"ADV_IT, "+
			"DSSUR_CREDIT , "+
			"UOFSUR_CREDIT , "+
			"FCSUR_CREDIT , "+
			"TRSUR_CREDIT , "+
			"VAIABLE_CHARGES,"+
			"TOTAL_AMOUNT,"+
			"UNITS_ADJUSTED,"+
			"AD_CLIENT_ID,"+                                  
			"AD_ORG_ID,"+
			"ISACTIVE,"+
			"CREATED,"+                                        
			"UPDATED,"+                                            
			"CREATEDBY,"+                                         
			"UPDATEDBY) values("+    
			int_NAME_CONTACTS_DETAIL_ID + "," +
			dbl_WE_AQTA + "," +
			dbl_WE_AQTA2 + "," +
			dbl_WE_AQTA3 + "," +
			dbl_WE_AQTA4 + "," +
			dbl_WE_AQTA5 + "," +
			dbl_WE_AQTA7 + "," +
			dbl_WE_ADMC + "," +
			int_CP_WAPDAEMPLOYEE_ID + ","+
			"(select WCD_CODE FROM TBL_MD_WAPDACOMPANYDEPTCODES inner join TBL_MD_WAPDAEMPLOYEE on WE_WDC_ID_REF = WCD_ID where WE_CUST_ID_REF="+p_int_CustID+"),"+
			"nvl("+record_adj_WE.get(new String("6"))+",0),"+
			"nvl("+record_adj_WE.get(new String("18"))+",0),"+
			"nvl("+record_adj_WE.get(new String("36"))+",0),"+
			"nvl("+record_adj_WE.get(new String("39"))+",0),"+
			"nvl("+record_adj_WE.get(new String("40"))+",0),"+
			"nvl("+record_adj_WE.get(new String("41"))+",0),"+
			"nvl("+record_adj_WE.get(new String("42"))+",0),"+
			"nvl("+record_adj_WE.get(new String("14"))+",0),"+
			total_amount_WE+","+
			makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_WEUNITSADJUSTED")) + "," +
			"0,0,'Y',sysdate,sysdate,0,0)";
	
	log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery_WE  is updated@"+str_InsertQuery_WE);
	///////////////////////////////////
	
	//***********  CP_CURRENTMETERINFO  ********		
	String Category = getData("tbl_CustomerBillAdjustment","UCBILLA_CATAGORY");
	
	String str_InsertQuery4 = "";
	ArrayList<String> al_CMD_Queries = new ArrayList<String>();
//	ArrayList<String> al_CMDa_Queries = new ArrayList<String>();
	
	if (Category.equals("A"))
	{
//		int int_CP_CURRENTMETERINFO_ID = nextId("CP_CURRENTMETERINFO_SEQ");
			
		addNewTable("tbl_md_customermeterdetails","select * from tbl_md_customermeterdetails where CMD_CUST_ID_REF="+p_int_CustID +" and cmd_meterstatus>=0");
			
			while ( isNextRowAvailable("tbl_md_customermeterdetails") ) {
				String str_MeterType = getData("tbl_md_customermeterdetails","CMD_METERCATEGORY");
				
				String str_Feeder_Col 	= "";
				String str_Feeder_Value = "";
				String str_KVARH_Col 	= "";
				String str_KVARH_Value 	= "";
				String str_ResetNo_Col 	= "";
				String str_ResetNo_Value= "";
				String str_MRange_Col 	= "";
				String str_MRange_Value	= "";
				
				
				if (str_MeterType != null && str_MeterType.equals("1")){
					str_Feeder_Col = "FEEDER,";
					str_Feeder_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_F_ID_REF")) + ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else if(str_MeterType != null && str_MeterType.equals("2")){
					str_KVARH_Col = "KVARH_Code,";
					str_KVARH_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_KVARHCODE") )+ ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else if(str_MeterType != null && str_MeterType.equals("3")){
					str_ResetNo_Col = "RESETNO,";
					str_ResetNo_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_RESETNO")) + ",";
				//}else if( str_MeterType != null && (str_MeterType.equals("1") || str_MeterType.equals("2"))  ){
				//	str_MRange_Col = "METERRANGE,";
				//	str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else{
					log.fine("\n\nInvalid Meter Category.....................");
				}
				
//				String str_PrevMR_Query = "Select UMRMD_PresentReading from tbl_mrDetail "+
//					"inner join Tbl_MRMeterDetail on UMRD_id=UMRMD_UMRD_id_ref "+
//					"where "+
//					"umrmd_cmd_meter_id_ref="+getData("tbl_md_customermeterdetails","CMD_METER_ID")+
//					" and umrd_doc_id_ref= ( "+
//					"Select doc_id from tbl_doc_index "+
//					"inner join tbl_doc_types on doc_doct_id_ref=doct_id "+
//					"inner join tbl_doc_entities on doce_doc_id_ref=doc_id "+
//					"inner join tbl_doc_status on docS_ID=doc_docs_id_ref "+
//					"inner join tbl_md_billingCycles on doc_billcyc_Id_Ref=billCyc_id "+
//					"where doce_cust_id_ref="+p_int_CustID+
//					" and billcyc_Month=To_Date( "+
//					"(SELECT add_Months(billcyc_Month,-1) "+
//					"FROM tbl_md_OperationUnits t1 "+
//					"inner join tbl_md_OperationUnits t2 on t2.ou_id=t1.ou_parent_ref "+
//					"inner join tbl_md_billingcycles 	on t2.ou_billcyc_id_ref=billcyc_id "+
//					"WHERE t1.ou_id=(SELECT cust_ou_id_ref FROM tbl_md_customers WHERE cust_id="+p_int_CustID+") "+
//					") ,'dd-MM-yy') "+
//					"and doct_name in ('General','Ind. (upto 500KW)','Ind. (over 500KW)') "+
//					"and docS_name='Finalized' "+
//					") ";
//				
//				double int_previousMR = getIntFromSelectQuery(str_PrevMR_Query);
//					log.fine("**** "+str_PrevMR_Query+"\n\nResult:"+int_previousMR);

				
				//log.fine("\n\n..|||||||||||| str_MeterType="+str_MeterType+".......COL:"+str_MRange_Col);
				
				al_CMD_Queries.add("insert into CP_CURRENTMETERINFO("+
						"CU_NAMECONTACTS_DETAIL_ID,"+
						"CP_CURRENTMETERINFO_ID,"+
						"SETNO,"+
						"METERTYPE,"+
						str_Feeder_Col +
						str_KVARH_Col +
						str_ResetNo_Col+
						"METERNO,"+
						"LOCATION,"+
						"MANUFACTURER,"+
						"METERCODE,"+
						"MULTIPLYFACTOR,"+
						str_MRange_Col+
						"CHANGEDMR,"+
						"TOBECHANGEDMR,"+
						"UNITSADJUSTED,"+
						"METERSTATUS,"+
						//"PREVIOUSMR,"+
						"PREVIOUSMR,"+
						"AD_CLIENT_ID,"+                                  
						"AD_ORG_ID,"+
						"ISACTIVE,"+
						"CREATED,"+                                        
						"UPDATED,"+                                            
						"CREATEDBY,"+                  
						"UPDATEDBY) values("+
						int_NAME_CONTACTS_DETAIL_ID + "," +
						nextId("CP_CURRENTMETERINFO_SEQ") + "," +
						getData("tbl_md_customermeterdetails","CMD_SETNO")+","+
						getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+","+
						str_Feeder_Value +
						str_KVARH_Value +
						str_ResetNo_Value +
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERNUMBER"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_ML_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MANUF_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MT_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MULTIPLYINGFACTOR"))+","+
						str_MRange_Value+
						//makeQueryValue(getData("tbl_md_customermeterdetails","CMD_PRESENTREADING"))+","+
						"(select nvl(UMRMD_PREVIOUSREADING,0) from TBL_MRMETERDETAIL_DATAENTRY where UMRMD_UMRD_ID_REF=(select UMRD_ID from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION+")AND UMRMD_SETNO="+getData("tbl_md_customermeterdetails","CMD_SETNO")+" AND UMRMD_METERCATEGORY="+getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+"),"+
						"(select nvl(UMRMD_PRESENTREADING,0) from TBL_MRMETERDETAIL_DATAENTRY where UMRMD_UMRD_ID_REF=(select UMRD_ID from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION+")AND UMRMD_SETNO="+getData("tbl_md_customermeterdetails","CMD_SETNO")+" AND UMRMD_METERCATEGORY="+getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+"),"+
						"(select nvl(UMRMD_UNITSADVANCED,0) from TBL_MRMETERDETAIL_DATAENTRY where UMRMD_UMRD_ID_REF=(select UMRD_ID from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION+")AND UMRMD_SETNO="+getData("tbl_md_customermeterdetails","CMD_SETNO")+" AND UMRMD_METERCATEGORY="+getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+"),"+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERSTATUS"))+","+
						//makeQueryValue(getData("tbl_md_customermeterdetails","CMD_PREVIOUSREADING"))+","+
						"(select nvl(UMRMD_PREVIOUSMONTHREADING,0) from TBL_MRMETERDETAIL_DATAENTRY where UMRMD_UMRD_ID_REF=(select UMRD_ID from TBL_MRDETAIL_DATAENTRY where UMRD_DOC_ID_REF="+docId+" and UMRD_VERSION="+int_CURRENT_VERSION+")AND UMRMD_SETNO="+getData("tbl_md_customermeterdetails","CMD_SETNO")+" AND UMRMD_METERCATEGORY="+getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+"),"+
						//makeQueryValue(getData("tbl_md_customermeterdetails","CMD_PRESENTREADING"))+","+
//						"(select CMD_PREVIOUSREADING from tbl_md_customermeterdetails where CMD_CUST_ID_REF = "+p_int_CustID+"),"+
//						"(select CMD_PRESENTREADING from tbl_md_customermeterdetails where CMD_CUST_ID_REF = "+p_int_CustID+"),"+
						"0,0,'Y',sysdate,sysdate,0,0)"
						);
				
		
				
				
				al_CMD_Queries.add("Update CP_BUTTONS set SUBMIT = 'N' WHERE  CU_NAMECONTACTS_DETAIL_ID = "+int_NAME_CONTACTS_DETAIL_ID);
				
				
				
			} // while	
			
			/*while ( isNextRowAvailable("TBL_MRMeterDetail") ) 
			{
				al_CMDa_Queries.add("update CP_CURRENTMETERINFO "+
									"set TOBECHANGEDMR = "+makeQueryValue(getData("TBL_MRMeterDetail","UMRMD_PRESENTREADING")) + ","+
									"UNITSADJUSTED	= "+makeQueryValue(getData("TBL_MRMeterDetail","UMRMD_UNITSADVANCED")) + ""+
									" where SETNO = "+makeQueryValue(getData("TBL_MRMeterDetail","UMRMD_SETNO")) +"");
			}	
			*/
		//***********  CP_TOTALUNITS  ********		
		int int_CP_TOTALUNITS_ID = nextId("CP_TOTALUNITS_SEQ");
		
		//**************************
		if (int_cta_id_Ref == 1 )
		str_InsertQuery4 = "insert into CP_TOTALUNITS("+
				"CU_NAMECONTACTS_DETAIL_ID,"+
				"CP_TOTALUNITS_ID,"+
				"TOTAL_UNIT_ADJUSTED,"+
				"UNITS_ADJUSTED_OFFPEAK_KWH,"+
				"UNITS_ADJUSTED_OFFPEAK_KVARH,"+
				"UNITS_ADJUSTED_OFFPEAK_MDI,"+
				"UNITS_ADJUSTED_PEAK_KWH,"+
				"UNITS_ADJUSTED_PEAK_KVARH,"+
				"UNITS_ADJUSTED_PEAK_MDI,"+
//				"UNITS_CHARGED,"+
//				"UNITS_CHARGED_OFFPEAK_KWH,"+
//				"UNITS_CHARGED_OFFPEAK_KVARH,"+
//				"UNITS_CHARGED_OFFPEAK_MDI,"+
//				"UNITS_CHARGED_PEAK_KWH,"+
//				"UNITS_CHARGED_PEAK_KVARH,"+
//				"UNITS_CHARGED_PEAK_MDI,"+
				"BILLING_MONTH,"+
				"NOOFMONTHS,"+
				"CALCULATE_ADJUSTMENTS,"+
				"FLAG,"+
				"CONNECTION_TYPE,"+
				"AD_CLIENT_ID,"+                                  
				"AD_ORG_ID,"+
				"ISACTIVE,"+
				"CREATED,"+                                        
				"UPDATED,"+                                            
				"CREATEDBY,"+                                         
				"UPDATEDBY ," +
				"UNITS_ADJUSTED_PEAK_KWHNM,"+
				"UNITS_ADJUSTED_OFFPEAK_KWHNM,"+
				"UNITS_ADJUSTED_PEAK_KVARHNM,"+
				"UNITS_ADJUSTED_OFFPEAK_KVARHNM,"+
				"UNITS_ADJUSTED_PEAK_MDINM,"+
				"UNITS_ADJUSTED_OFFPEAK_MDINM ,"+
				"TOTAL_UNIT_ADJUSTEDNM , "+
				"IS_CTA_ID_REF ,BATCH "+														
				") values("+
				int_NAME_CONTACTS_DETAIL_ID + "," +
				int_CP_TOTALUNITS_ID + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_TOTALUNITADJUSTED")) + " -  " +
				( makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT")))  + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KWH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KVARH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_MDI")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KWH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KVARH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_MDI")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KWH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KVARH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_MDI")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KWH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KVARH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_MDI")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_BILLCYC_ID_REF")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_NOOFMONTHS")) + "," +
//				"'N'," +
                "'Y'," +   // Change by najib . adjustment should be calculated againg after changing units or adj units
				"0,"+
				int_ConnectionType+","+ 
				"0,0,'Y',sysdate,sysdate,0,0 ," +
			" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KWH_EXPORT")) + "," +
			" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KWH_EXPORT")) + "," +
			" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KVARH_EXPORT")) + "," +
			" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KVRH_EXPORT")) + "," +
			" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_MDI_EXPORT")) + "," +
			" -  "+ (makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_MDI_EXPORT"))) + " , " +				
			"- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT"))) + " ," +
				int_cta_id_Ref+" , "+int_b_id_Ref+"  "+ 
				")";
		else 
			str_InsertQuery4 = "insert into CP_TOTALUNITS("+
					"CU_NAMECONTACTS_DETAIL_ID,"+
					"CP_TOTALUNITS_ID,"+
					"TOTAL_UNIT_ADJUSTED,"+
					"UNITS_ADJUSTED_OFFPEAK_KWH,"+
					"UNITS_ADJUSTED_OFFPEAK_KVARH,"+
					"UNITS_ADJUSTED_OFFPEAK_MDI,"+
					"UNITS_ADJUSTED_PEAK_KWH,"+
					"UNITS_ADJUSTED_PEAK_KVARH,"+
					"UNITS_ADJUSTED_PEAK_MDI,"+
//					"UNITS_CHARGED,"+
//					"UNITS_CHARGED_OFFPEAK_KWH,"+
//					"UNITS_CHARGED_OFFPEAK_KVARH,"+
//					"UNITS_CHARGED_OFFPEAK_MDI,"+
//					"UNITS_CHARGED_PEAK_KWH,"+
//					"UNITS_CHARGED_PEAK_KVARH,"+
//					"UNITS_CHARGED_PEAK_MDI,"+
					"BILLING_MONTH,"+
					"NOOFMONTHS,"+
					"CALCULATE_ADJUSTMENTS,"+
					"FLAG,"+
					"CONNECTION_TYPE,"+
					"AD_CLIENT_ID,"+                                  
					"AD_ORG_ID,"+
					"ISACTIVE,"+
					"CREATED,"+                                        
					"UPDATED,"+                                            
					"CREATEDBY,"+                                         
					"UPDATEDBY ," +
					"UNITS_ADJUSTED_PEAK_KWHNM,"+
					"UNITS_ADJUSTED_OFFPEAK_KWHNM,"+
					"UNITS_ADJUSTED_PEAK_KVARHNM,"+
					"UNITS_ADJUSTED_OFFPEAK_KVARHNM,"+
					"UNITS_ADJUSTED_PEAK_MDINM,"+
					"UNITS_ADJUSTED_OFFPEAK_MDINM ,"+
					"TOTAL_UNIT_ADJUSTEDNM , "+
					"IS_CTA_ID_REF ,BATCH"+														
					") values("+
					int_NAME_CONTACTS_DETAIL_ID + "," +
					int_CP_TOTALUNITS_ID + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_TOTALUNITADJUSTED")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KWH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KVARH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_MDI")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KWH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KVARH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_MDI")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KWH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KVARH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_MDI")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KWH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KVARH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_MDI")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_BILLCYC_ID_REF")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_NOOFMONTHS")) + "," +
//					"'N'," +
	                "'Y'," +   // Change by najib . adjustment should be calculated againg after changing units or adj units
					"0,"+
					int_ConnectionType+","+ 
					"0,0,'Y',sysdate,sysdate,0,0 ," +
				" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KWH_EXPORT")) + "," +
				" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KWH_EXPORT")) + "," +
				" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KVARH_EXPORT")) + "," +
				" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KVRH_EXPORT")) + "," +
				" -  "+ makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_MDI_EXPORT")) + "," +
				" -  "+ (makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_MDI_EXPORT"))) + " , " +				
				"- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT"))) + " ," +
					int_cta_id_Ref+", "+int_b_id_Ref+" "+ 
					")";
		
				
		log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery1  is updated@"+str_InsertQuery4);
		
	}//end if category
	else
	{
//		int int_CP_CURRENTMETERINFO_ID = nextId("CP_CURRENTMETERINFO_SEQ");
			
		addNewTable("tbl_md_customermeterdetails","select * from tbl_md_customermeterdetails where CMD_CUST_ID_REF="+p_int_CustID +" and cmd_meterstatus>=0");
			
			while ( isNextRowAvailable("tbl_md_customermeterdetails") ) {
				String str_MeterType = getData("tbl_md_customermeterdetails","CMD_METERCATEGORY");
				
				String str_Feeder_Col 	= "";
				String str_Feeder_Value = "";
				String str_KVARH_Col 	= "";
				String str_KVARH_Value 	= "";
				String str_ResetNo_Col 	= "";
				String str_ResetNo_Value= "";
				String str_MRange_Col 	= "";
				String str_MRange_Value	= "";
				
				
				if (str_MeterType != null && str_MeterType.equals("1")){
					str_Feeder_Col = "FEEDER,";
					str_Feeder_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_F_ID_REF")) + ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else if(str_MeterType != null && str_MeterType.equals("2")){
					str_KVARH_Col = "KVARH_Code,";
					str_KVARH_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_KVARHCODE") )+ ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else if(str_MeterType != null && str_MeterType.equals("3")){
					str_ResetNo_Col = "RESETNO,";
					str_ResetNo_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_RESETNO")) + ",";
				//}else if( str_MeterType != null && (str_MeterType.equals("1") || str_MeterType.equals("2"))  ){
				//	str_MRange_Col = "METERRANGE,";
				//	str_MRange_Value = makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERRANGE")) + ",";
				}else{
					log.fine("\n\nInvalid Meter Category .....................");
				}
				
		
				
				al_CMD_Queries.add("insert into CP_CURRENTMETERINFO("+
						"CU_NAMECONTACTS_DETAIL_ID,"+
						"CP_CURRENTMETERINFO_ID,"+
						"SETNO,"+
						"METERTYPE,"+
						str_Feeder_Col +
						str_KVARH_Col +
						str_ResetNo_Col+
						"METERNO,"+
						"LOCATION,"+
						"MANUFACTURER,"+
						"METERCODE,"+
						"MULTIPLYFACTOR,"+
						str_MRange_Col+
						"CHANGEDMR,"+
						"METERSTATUS,"+
						"PREVIOUSMR,"+
						"AD_CLIENT_ID,"+                                  
						"AD_ORG_ID,"+
						"ISACTIVE,"+
						"CREATED,"+                                        
						"UPDATED,"+                                            
						"CREATEDBY,"+                  
						"UPDATEDBY) values("+
						int_NAME_CONTACTS_DETAIL_ID + "," +
						nextId("CP_CURRENTMETERINFO_SEQ") + "," +
						getData("tbl_md_customermeterdetails","CMD_SETNO")+","+
						getData("tbl_md_customermeterdetails","CMD_METERCATEGORY")+","+
						str_Feeder_Value +
						str_KVARH_Value +
						str_ResetNo_Value +
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERNUMBER"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_ML_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MANUF_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MT_ID_REF"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_MULTIPLYINGFACTOR"))+","+
						str_MRange_Value+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_PRESENTREADING"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_METERSTATUS"))+","+
						makeQueryValue(getData("tbl_md_customermeterdetails","CMD_PREVIOUSREADING"))+","+
						"0,0,'Y',sysdate,sysdate,0,0)"
						);
			} // while	
			
		//***********  CP_TOTALUNITS  ********		
		int int_CP_TOTALUNITS_ID = nextId("CP_TOTALUNITS_SEQ");
		
		//**************************
		if(int_cta_id_Ref ==1 )
		str_InsertQuery4 = "insert into CP_TOTALUNITS("+
				"CU_NAMECONTACTS_DETAIL_ID,"+
				"CP_TOTALUNITS_ID,"+
				"TOTAL_UNIT_ADJUSTED,"+
				"UNITS_ADJUSTED_OFFPEAK_KWH,"+
				"UNITS_ADJUSTED_OFFPEAK_KVARH,"+
				"UNITS_ADJUSTED_OFFPEAK_MDI,"+
				"UNITS_ADJUSTED_PEAK_KWH,"+
				"UNITS_ADJUSTED_PEAK_KVARH,"+
				"UNITS_ADJUSTED_PEAK_MDI,"+
//				"UNITS_CHARGED,"+
//				"UNITS_CHARGED_OFFPEAK_KWH,"+
//				"UNITS_CHARGED_OFFPEAK_KVARH,"+
//				"UNITS_CHARGED_OFFPEAK_MDI,"+
//				"UNITS_CHARGED_PEAK_KWH,"+
//				"UNITS_CHARGED_PEAK_KVARH,"+
//				"UNITS_CHARGED_PEAK_MDI,"+
				"BILLING_MONTH,"+
				"NOOFMONTHS,"+
				"CALCULATE_ADJUSTMENTS,"+
				"FLAG,"+
				"AD_CLIENT_ID,"+                                  
				"AD_ORG_ID,"+
				"ISACTIVE,"+
				"CREATED,"+                                        
				"UPDATED,"+                                            
				"CREATEDBY,"+                                         
				"UPDATEDBY ," +
				"UNITS_ADJUSTED_PEAK_KWHNM,"+
				"UNITS_ADJUSTED_OFFPEAK_KWHNM,"+
				"UNITS_ADJUSTED_PEAK_KVARHNM,"+
				"UNITS_ADJUSTED_OFFPEAK_KVARHNM,"+
				"UNITS_ADJUSTED_PEAK_MDINM,"+
				"UNITS_ADJUSTED_OFFPEAK_MDINM ,"+
				"TOTAL_UNIT_ADJUSTEDNM ,"+
				"IS_CTA_ID_REF , BATCH "+	
				
				") values("+
				int_NAME_CONTACTS_DETAIL_ID + "," +
				int_CP_TOTALUNITS_ID + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_TOTALUNITADJUSTED")) + " " +
			 "-  "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT"))) + " ," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KWH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KVARH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_MDI")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KWH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KVARH")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_MDI")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KWH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KVARH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_MDI")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KWH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KVARH")) + "," +
//				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_MDI")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_BILLCYC_ID_REF")) + "," +
				makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_NOOFMONTHS")) + "," +
				"'Y',1,0,0,'Y',sysdate,sysdate,0,0 ," +
			 "- "+	(makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KWH_EXPORT"))) + "," +
			 "- "+	(makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KWH_EXPORT"))) + "," +
			 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KVARH_EXPORT"))) + "," +
			 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KVRH_EXPORT"))) + "," +
			 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_MDI_EXPORT"))) + "," +
			 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_MDI_EXPORT"))) + " ," +
			 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT"))) + " ," +
				int_cta_id_Ref+" , "+int_b_id_Ref+" "+ 
				")";
		else 
			str_InsertQuery4 = "insert into CP_TOTALUNITS("+
					"CU_NAMECONTACTS_DETAIL_ID,"+
					"CP_TOTALUNITS_ID,"+
					"TOTAL_UNIT_ADJUSTED,"+
					"UNITS_ADJUSTED_OFFPEAK_KWH,"+
					"UNITS_ADJUSTED_OFFPEAK_KVARH,"+
					"UNITS_ADJUSTED_OFFPEAK_MDI,"+
					"UNITS_ADJUSTED_PEAK_KWH,"+
					"UNITS_ADJUSTED_PEAK_KVARH,"+
					"UNITS_ADJUSTED_PEAK_MDI,"+
//					"UNITS_CHARGED,"+
//					"UNITS_CHARGED_OFFPEAK_KWH,"+
//					"UNITS_CHARGED_OFFPEAK_KVARH,"+
//					"UNITS_CHARGED_OFFPEAK_MDI,"+
//					"UNITS_CHARGED_PEAK_KWH,"+
//					"UNITS_CHARGED_PEAK_KVARH,"+
//					"UNITS_CHARGED_PEAK_MDI,"+
					"BILLING_MONTH,"+
					"NOOFMONTHS,"+
					"CALCULATE_ADJUSTMENTS,"+
					"FLAG,"+
					"AD_CLIENT_ID,"+                                  
					"AD_ORG_ID,"+
					"ISACTIVE,"+
					"CREATED,"+                                        
					"UPDATED,"+                                            
					"CREATEDBY,"+                                         
					"UPDATEDBY ," +
					"UNITS_ADJUSTED_PEAK_KWHNM,"+
					"UNITS_ADJUSTED_OFFPEAK_KWHNM,"+
					"UNITS_ADJUSTED_PEAK_KVARHNM,"+
					"UNITS_ADJUSTED_OFFPEAK_KVARHNM,"+
					"UNITS_ADJUSTED_PEAK_MDINM,"+
					"UNITS_ADJUSTED_OFFPEAK_MDINM ,"+
					"TOTAL_UNIT_ADJUSTEDNM ,"+
					"IS_CTA_ID_REF , BATCH"+	
					
					") values("+
					int_NAME_CONTACTS_DETAIL_ID + "," +
					int_CP_TOTALUNITS_ID + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_TOTALUNITADJUSTED")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KWH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_KVARH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_OP_MDI")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KWH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_KVARH")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJUSTED_P_MDI")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KWH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_KVARH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_OP_MDI")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KWH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_KVARH")) + "," +
//					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITCHARGED_P_MDI")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_BILLCYC_ID_REF")) + "," +
					makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_NOOFMONTHS")) + "," +
					"'Y',1,0,0,'Y',sysdate,sysdate,0,0 ," +
				 "- "+	(makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KWH_EXPORT"))) + "," +
				 "- "+	(makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KWH_EXPORT"))) + "," +
				 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_KVARH_EXPORT"))) + "," +
				 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_KVRH_EXPORT"))) + "," +
				 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_P_MDI_EXPORT"))) + "," +
				 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_UNITADJ_OP_MDI_EXPORT"))) + " ," +
				 "- "+	(	makeQueryValue(getData("tbl_CustomerBillAdjustment","UCBILLA_KWH_TOTALADJ_EXPORT"))) + " ," +
					int_cta_id_Ref+"  , "+int_b_id_Ref+" "+ 
				")";
				
		log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery4  is updated@"+str_InsertQuery4);		
	}//end of else category
	
	// Units charged inserting .... 
	
//	al_CMD_Queries.add("insert into CP_CURRENTMETERINFO("+
	
	str_Criteria = "SELECT * FROM TBL_UNITADJUSTED WHERE UC_DOC_ID_REF = "+docId+" and UC_VERSION="+int_CURRENT_VERSION;
	if( !(addNewTable("TBL_UNITADJUSTED",str_Criteria)) ){
		log.fine("TBL_UNITADJUSTED Table could not be added in Document....."+str_Criteria);
		throw fail("TBL_UNITADJUSTED of document " + docId + " could not be read.");
	}
	while (isNextRowAvailable("TBL_UNITADJUSTED") ){
		log.fine("Units charging inserting here .****.....");
		
		al_CMD_Queries.add("INSERT INTO CP_TOTALUNITS_CHARGED ( \n"+
				  " CU_NAMECONTACTS_DETAIL_ID, \n"+
			    " CP_TOTALUNITS_CHARGED_ID, \n"+			  
		        " UNITS_CHARGED_OFFPEAK_KWH, \n"+
		        " UNITS_CHARGED_PEAK_KWH, \n"+
		        "  UNITS_CHARGED_OFFPEAK_KVARH, \n"+
		        "  UNITS_CHARGED_OFFPEAK_MDI, \n"+		        
		        "  UNITS_CHARGED_PEAK_KVARH, \n"+
		        "  UNITS_CHARGED_PEAK_MDI, \n"+
		        "  READ_ONLY, \n"+
		        "  CONNECTION_TYPE, \n"+
		        "  UNITS_CHARGED, \n"+	        
		        "  UNITS_CHARGED_OFFPEAK_KVARHNM, \n"+
		        "  UNITS_CHARGED_OFFPEAK_MDINM, \n"+
		        "  UNITS_CHARGED_PEAK_KVARHNM, \n"+
		        "   UNITS_CHARGED_PEAK_MDINM, \n"+
		        "  UNITS_CHARGEDNM, \n"+
		        "  IS_CTA_ID_REF, \n"+
		        "  UNITS_CHARGED_OFFPEAK_KWHNM, \n"+
		        "   UNITS_CHARGED_PEAK_KWHNM, \n"+
		        "  BILLING_MONTH ,\n"+
			        "AD_CLIENT_ID,"+                                  
					"AD_ORG_ID,"+
					"ISACTIVE,"+
					"CREATED,"+                                        
					"UPDATED,"+                                            
					"CREATEDBY,"+                  
					"UPDATEDBY "+

					") values("+
					int_NAME_CONTACTS_DETAIL_ID + ", CP_TOTALUNITS_CHARGED_ID.nextval ," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_OP_KWH")) + "," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_P_KWH")) + "," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_OP_KVARH")) + "," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_OP_MDI")) + "," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_P_KVARH")) + "," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED_P_MDI")) + "," +
					"'',''," +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_UNITCHARGED")) + ", " +
//					"'Y',1,0,0,'Y',sysdate,sysdate ," +
					"'','','','','','','','', " +
					makeQueryValue(getData("TBL_UNITADJUSTED","UC_BILLCYC_ID_REF"))+ ", " +
					"0,0,'Y',sysdate,sysdate,0,0)"
						)		 ;
	}
		
//	 UC_CUST_ID_REF,
//     UC_BILLCYC_ID_REF,
//     UC_UNITCHARGED_P_KWH,
//     UC_UNITCHARGED_OP_KWH,
//     UC_TOTALUNITCHARGED,
//     UC_UNITCHARGED_P_KVARH,
//     UC_UNITCHARGED_OP_KVARH,
//     UC_UNITCHARGED_P_MDI,
//     UC_UNITCHARGED_OP_MDI,
//     UC_VERSION,
//     UC_DOC_ID_REF
	
	
	
	
	
	
		//***********  CP_SUBSIDIES_ADJUSTEMENTS  ********	
	int int_CP_SUBSIDIES_ADJUSTEMENTS_ID = nextId("CP_SUBSIDIES_ADJUSTEMENTS_SEQ");
	
	//**************************
	String str_InsertQuery5 = "insert into CP_SUBSIDIES_ADJUSTEMENTS("+
			"CU_NAMECONTACTS_DETAIL_ID,"+
			"CP_SUBSIDIES_ADJUSTEMENTS_ID,"+
//			"FEDERAL_OTHERS,"+
//			"PROVINCIAL_OTHERS,"+
			"FEDERAL_OTHERS_ADJ,"+
			"PROVINCIAL_OTHERS_ADJ,"+
//			"FEDERAL_OTHERS_TB,"+
//			"PROVINCIAL_OTHERS_TB,"+
			"TOTAL_ADJUSTMENTS,"+
			"AGRICULTURETODRELESF,"+
			"AD_CLIENT_ID,"+                                  
			"AD_ORG_ID,"+
			"ISACTIVE,"+
			"CREATED,"+                                        
			"UPDATED,"+                                            
			"CREATEDBY,"+                                         
			"UPDATEDBY) values("+
			int_NAME_CONTACTS_DETAIL_ID + "," +
			int_CP_SUBSIDIES_ADJUSTEMENTS_ID + ","+
//			"nvl("+record.get(new String("29"))+",0),"+
//			"nvl("+record.get(new String("16"))+",0),"+
			"nvl("+record_adj.get(new String("29"))+",0),"+
			"nvl("+record_adj.get(new String("16"))+",0),"+
//			"nvl("+record.get(new String("29"))+",0) - nvl("+record_adj.get(new String("29"))+",0),"+
//			"nvl("+record.get(new String("16"))+",0) - nvl("+record_adj.get(new String("16"))+",0),"+
			subsidyTotal+","+
			"nvl("+record_adj.get(new String("27"))+",0),"+
			"0,0,'Y',sysdate,sysdate,0,0)";

	log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery5  is updated@"+str_InsertQuery5);
	//***********  CU_NAMECONTACTS_APPROVAL  ********
	//*************************
	int int_CP_TRAN_PREAPPR_ID = nextId("CP_TRAN_PREAPPR_SEQ");//getIntFromSelectQuery(str_q);
	
	String str_InsertQuery6 = "Insert into CP_TRAN_PREAPPR ("+
					"CU_NAMECONTACTS_DETAIL_ID,"+
					"CP_TRAN_PREAPPR_ID," +
					"REF_NO,"+
					"AD_CLIENT_ID,"+                                       
					"AD_ORG_ID,"+
					"ISACTIVE,"+
					"CREATED,"+                                        
					"UPDATED,"+                                            
					"CREATEDBY,"+                                         
					"UPDATEDBY) values("+
					int_NAME_CONTACTS_DETAIL_ID + "," +
					int_CP_TRAN_PREAPPR_ID+ "," +
					"NVL('"+str_Auth_Name+"',' '),"+
					"0,0,'Y',sysdate,sysdate,0,0)";
	
	log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery6  is updated@"+str_InsertQuery6);
	//***********  CU_TARIFF_BUTTONS  ********
	//*************************
	int int_CP_BUTTONS_ID = nextId("CP_BUTTONS_SEQ");//getIntFromSelectQuery(str_q);
	
	String str_InsertQuery7 = "";
	
	if (str_STATUS.equals("Submitted"))
	{
		str_InsertQuery7 = "Insert into CP_BUTTONS("+
						"CU_NAMECONTACTS_DETAIL_ID,"+
						"CP_BUTTONS_ID,"+
						"DOCID,"+
						"STATUS,"+
						"SUBMIT,"+
						"APPROVE,"+
						"REJECT,"+
						"ALLOWEDIT,"+
						"AD_CLIENT_ID,"+                                       
						"AD_ORG_ID,"+
						"ISACTIVE,"+
						"CREATED,"+                                        
						"UPDATED,"+                                            
						"CREATEDBY,"+                                         
						"UPDATEDBY) values("+
						int_NAME_CONTACTS_DETAIL_ID + "," +
						int_CP_BUTTONS_ID+ ","+
						docId+",'"+str_STATUS+"',"+
						"'N','Y','Y','Y',"+
						"0,0,'Y',sysdate,sysdate,0,0)";
	}
	else if (str_STATUS.equals("Editing Allowed"))
	{   
		if (Category.equals("B") ||Category.equals("P") ||Category.equals("R")||Category.equals("W") ) {
		
		str_InsertQuery7 = "Insert into CP_BUTTONS("+
						"CU_NAMECONTACTS_DETAIL_ID,"+
						"CP_BUTTONS_ID,"+
						"DOCID,"+
						"STATUS,"+
						"SUBMIT,"+
						"APPROVE,"+
						"REJECT,"+
						"ALLOWEDIT,"+
						"AD_CLIENT_ID,"+                                       
						"AD_ORG_ID,"+
						"ISACTIVE,"+
						"CREATED,"+                                        
						"UPDATED,"+                                            
						"CREATEDBY,"+                                         
						"UPDATEDBY) values("+
						int_NAME_CONTACTS_DETAIL_ID + "," +
						int_CP_BUTTONS_ID+ ","+
						docId+",'"+str_STATUS+"',"+
						"'Y','N','N','N',"+
						"0,0,'Y',sysdate,sysdate,0,0)";
		}
		else {
			str_InsertQuery7 = "Insert into CP_BUTTONS("+
					"CU_NAMECONTACTS_DETAIL_ID,"+
					"CP_BUTTONS_ID,"+
					"DOCID,"+
					"STATUS,"+
					"SUBMIT,"+
					"APPROVE,"+
					"REJECT,"+
					"ALLOWEDIT,"+
					"AD_CLIENT_ID,"+                                       
					"AD_ORG_ID,"+
					"ISACTIVE,"+
					"CREATED,"+                                        
					"UPDATED,"+                                            
					"CREATEDBY,"+                                         
					"UPDATEDBY) values("+
					int_NAME_CONTACTS_DETAIL_ID + "," +
					int_CP_BUTTONS_ID+ ","+
					docId+",'"+str_STATUS+"',"+
					"'N','N','N','N',"+
					"0,0,'Y',sysdate,sysdate,0,0)";} 
	}	
	else if (str_STATUS.equals("Approved") || str_STATUS.equals("Rejected"))
	{
		str_InsertQuery7 = "Insert into CP_BUTTONS("+
						"CU_NAMECONTACTS_DETAIL_ID,"+
						"CP_BUTTONS_ID,"+
						"DOCID,"+
						"STATUS,"+
						"SUBMIT,"+
						"APPROVE,"+
						"REJECT,"+
						"ALLOWEDIT,"+
						"AD_CLIENT_ID,"+                                       
						"AD_ORG_ID,"+
						"ISACTIVE,"+
						"CREATED,"+                                        
						"UPDATED,"+                                            
						"CREATEDBY,"+                                         
						"UPDATEDBY) values("+
						int_NAME_CONTACTS_DETAIL_ID + "," +
						int_CP_BUTTONS_ID+ ","+
						docId+",'"+str_STATUS+"',"+
						"'N','N','N','N',"+
						"0,0,'Y',sysdate,sysdate,0,0)";
	}	
	log.fine("@@@@@@@@@@@@@@\t @str_InsertQuery7    is updated@"+str_InsertQuery7);
	
	String str_InsertQuery8= "update CU_NAMECONTACTS_DETAIL"+
							" set ACR_DOC_ID_REF="+docId+""+
							" where CU_NAMECONTACTS_DETAIL_ID="+int_NAME_CONTACTS_DETAIL_ID +"";
	
	//*************************
	boolean bln_IsInserted = true;
		//bln_IsInserted = addToTransaction(str_InsertQuery1);
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery2);
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery_WE);
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery4);	
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery5);
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery6);
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery7);
	
	//****** Customer Detail
	if ((null != al_CustDetails) && (0 != al_CustDetails.size())){
		for (int i=0; i<al_CustDetails.size(); i++){
			if (bln_IsInserted){
				bln_IsInserted = addToTransaction((String)al_CustDetails.get(i));
			}
		}
	}
	if(bln_IsInserted)
		bln_IsInserted = addToTransaction(str_InsertQuery8);	
	
	//****** History Detail
	/*if ((null != al_HistoryQuery) && (0 != al_HistoryQuery.size())){
		for (int i=0; i<al_HistoryQuery.size(); i++){
			if (bln_IsInserted){
				bln_IsInserted = addToTransaction((String)al_HistoryQuery.get(i));
			}
		}
	}*/
	
	if ((null != al_conHistory_Quries) && (0 != al_conHistory_Quries.size())){
		for (int i=0; i<al_conHistory_Quries.size(); i++){
			if (bln_IsInserted){
				bln_IsInserted = addToTransaction((String)al_conHistory_Quries.get(i));
			}
		}
	}
	
	
	if ((null != al_CMD_Queries) && (0 != al_CMD_Queries.size())){
		for (int i=0; i<al_CMD_Queries.size(); i++){
			if (bln_IsInserted){
				bln_IsInserted = addToTransaction((String)al_CMD_Queries.get(i));
			}
		}
	}	
	
	// commit / rollback is done by the caller (load)
	return bln_IsInserted;
}

}
