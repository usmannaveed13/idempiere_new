package com.lesco.process.process.cm;

import java.io.File;
import java.sql.Statement;


import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

public class Pbl_cls_Reconcile_MR_History extends SvrProcess {
	/** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo (RtnError, StartWindowFromProcess, refresh / close) */
	protected String doIt() throws Exception
	{
		return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
	}

	int 		m_int_table_id,m_int_recID;
	String 		m_str_TableName;
	CmProcessInfo m_obj_pi; // iDempiere: was ProcessInfo
	int 		m_int_pid;
	private int m_User_ID = 0;
	String		str_Errors="";
	String   fordoit = "";
	pbl_cls_Document obj_doc = new pbl_cls_Document();
	pbl_cls_CMDocument doc_userData = new pbl_cls_CMDocument();
	File file=null;
	File file1=null;
	String path="";
	String path_s="";
	String str_subdiv, str_batch, str_path, str_filename;
	@Override
	protected void prepare() {
		// TODO Auto-generated method stub
		
	}
	
	
		protected String legacyDoIt() throws Exception {
		// TODO Auto-generated method stub
				ErrorDescription.pbl_bln_PrepareErrors();
				
				System.out.println("Class Pbl_cls_Reconcile_MR_History started ........");
				Statement st_ST = DB.createStatement();
				m_obj_pi 		= new CmProcessInfo(getProcessInfo()); // iDempiere: was getProcessInfo()
				m_int_pid 		= m_obj_pi.getAD_Process_ID();
				m_int_table_id	= getTable_ID();
				m_int_recID 	= getRecord_ID();
				m_User_ID = m_obj_pi.getAD_User_ID();
				System.out.println("The process ID for this Button Click...= "+m_int_pid);
				System.out.println("Table ID : " +m_int_table_id);
				System.out.println("**************************");
				System.out.println("Record id ="+m_int_recID);
				System.out.println("**************************");
				System.out.println("**************************");
				System.out.println("m_User_ID ="+m_User_ID);
				System.out.println("**************************");
				//*******************************
				
				if (m_int_pid==1002064){
					System.out.println("*** Process for Defective meter history and Reconile started here .*****  ") ;
					System.out.println("*** Process for Defective meter history and Reconile started here .*****  ") ;
					String selecQ  = " SELECT BILL_MONTH, BATCH_NO FROM Reconcile_tab1 WHERE DEF_MTR_ST8_ID =  "+m_int_recID ;
					
					int bill_id = 0;
					int int_batch_no = 0;
					
					obj_doc.prt_vid_setQuery(selecQ);	
					
					bill_id = Integer.parseInt(obj_doc.pbl_bln_executeQuery(1));
					int_batch_no = Integer.parseInt(obj_doc.pbl_bln_executeQuery(2));
					
					System.out.println("bill cyc id is<><><><><> "+bill_id);
					System.out.println("bill cyc id is<><><><><> "+bill_id);
					
					String MonthcheckQ = " SELECT BILLCYC_ID, to_char(BILLCYC_MONTH,'MON-YYYY') FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ";
					int int_billcyc_id_ck = 0;
                    obj_doc.prt_vid_setQuery(MonthcheckQ);	
                    int_billcyc_id_ck = Integer.parseInt(obj_doc.pbl_bln_executeQuery(1));
                    String    billMonth_Pres = obj_doc.pbl_bln_executeQuery(2);
                    System.out.println(" present  Month is  "+billMonth_Pres);
                    System.out.println(" present  Month is  "+billMonth_Pres);
                    System.out.println(" present  Month is  "+billMonth_Pres);
                       
                    int bill_cyc_curr_Min_one  = int_billcyc_id_ck-1;
                    
                    String b_c_query  = "SELECT to_char(BILLCYC_MONTH,'MON-YYYY')  FROM TBL_MD_BILLINGCYCLES  WHERE BILLCYC_ID  = "+bill_cyc_curr_Min_one+" \n" ;
        			obj_doc.prt_vid_setQuery(b_c_query);
        			String billMonth_Prev = obj_doc.pbl_bln_executeQuery(1);
        			System.out.println("previous month is "+billMonth_Prev);
        			
        			// int_billcyc_id_ck = int_billcyc_id_ck;
        			
        			System.out.println("PERVIOUS MONTH IS ***************   "+billMonth_Prev);
        			System.out.println("PERVIOUS MONTH IS ***************   "+billMonth_Prev);
        			
        			System.out.println("billcyc_id is "+bill_id+ "      And int_billcyc_id_ck is  "+int_billcyc_id_ck+" and bill_cyc_curr_Min_one is   "+bill_cyc_curr_Min_one);
        			
        			
        			
        			if (bill_id==int_billcyc_id_ck ||bill_id==bill_cyc_curr_Min_one){ // month check here ... 
        				String checkStatus = " SELECT count(*) \n  "
			        						 + "  FROM TBL_DOC_INDEX \n  "
			        						 + "  INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF   = DOC_ID \n  "
			        						 + "  WHERE DOC_DOCT_ID_REF  IN (4, 5, 6) AND DOC_DOCS_ID_REF     <> 6 \n  "
			        						+ "   AND DOCE_CUST_ID_REF = 0  \n  "
			        						+ "   AND DOC_BILLCYC_ID_REF  =   "+bill_id+ "\n"   
			        						 + "  AND DOCE_B_ID_REF   =   "+int_batch_no+ "\n"   ;
        				obj_doc.prt_vid_setQuery(checkStatus);	
        				int count = Integer.parseInt(obj_doc.pbl_bln_executeQuery(1));
        				if (count ==0 ){
        					bill_id=bill_id+1;
        					String str_check_rec =  " SELECT  count(*) FROM TBL_MR_RECONCILE \n  "
        						     + "    inner join tbl_md_customers on cust_id = CUST_ID_REF \n  "
        						     + "    WHERE BILLCYC_ID_REF =   "+bill_id+ "\n"   
        						     + "   and cust_b_id_ref  =   "+int_batch_no+ "\n"   ;
        					
        					obj_doc.prt_vid_setQuery(str_check_rec);	
        					int count_exist_ref  = Integer.parseInt(obj_doc.pbl_bln_executeQuery(1));
        					if(count_exist_ref ==0){
        					// all work to been doing here............  
        						
        					String truncateq = "truncate table tbl_ORC_mrreconcile_data";
        					obj_doc.prt_vid_setQuery(truncateq);
        					obj_doc.pbl_bln_executeQuery();
        					String queryForDrop = " drop table tbl_ORC_mrreconcile_data ";
        					obj_doc.prt_vid_setQuery(queryForDrop);
        					obj_doc.pbl_bln_executeQuery();
        						
        				    String createTab_query = "CREATE table tbl_ORC_mrreconcile_data AS  \n  "
				                + "    SELECT  \n  "
				                + "         UMRD_CUST_ID_REF,  \n  "
				                 + "        UMRD_ID, \n  "
				                 + "        UMRD_BILLCYC_ID_REF  \n  "
				                + "     FROM VU_MRDETAIL  \n  "
				                + "     INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n  "
				                + "     WHERE UMRD_DOC_ID_REF > 0  \n  "
				                + "     AND UMRD_VERSION > 0  \n  "
				                + "     AND UMRD_BILLCYC_ID_REF BETWEEN "+bill_id+" - 11 AND "+bill_id+" - 1  \n  "
				                + "     AND CUST_B_ID_REF = "+int_batch_no+ "\n" ;
				        						
		        				    obj_doc.prt_vid_setQuery(createTab_query);
		        					obj_doc.pbl_bln_executeQuery();
		        						
		        				String createIndxQ = "CREATE index ind_orc_mrreconcile_data on tbl_ORC_mrreconcile_data(UMRD_ID) ";		
		        				obj_doc.prt_vid_setQuery(createIndxQ);
	        					obj_doc.pbl_bln_executeQuery();
        						
	        					String queryforInsertion = "INSERT INTO TBL_MR_RECONCILE  \n  "
	        							   + "     SELECT   \n  "
	        					             + "       UMRD_CUST_ID_REF CUST_ID_REF,  "+bill_id+" V_BILLCYC_ID,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_1,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH1_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_1,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_2,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_3,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_7,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_10,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH2_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_1,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_2,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_3,  \n  "
	        					          + "          MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_4,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_5,  \n  "
	        					          + "          MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_6,  \n  "
	        					          + "          MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_7,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_8,  \n  "
	        					         + "           MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_9,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_10,  \n  "
	        					           + "         MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KWH3_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_2,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH1_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_2,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_3,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH2_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_2,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_3,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) UNITS_KVARH3_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_2,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_3,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_8,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI1_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_2,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_3,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_4,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_5,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_6,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_7,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_9,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_10,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_11,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI2_12,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_1,  \n  "
	        					            + "        MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_5,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_6,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_7,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_8,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_9,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_10,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_11,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN ROUND(UMRMD_UNITSADVANCED*UMRMD_MULTIPLYINGFACTOR) ELSE 0 END) UNITS_MDI3_12,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_1,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_5,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_6,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_7,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_8,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_9,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_10,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_11,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH1_12,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_1,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_5,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_6,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_7,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_8,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_9,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_10,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_11,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH2_12,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_1,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_5,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_6,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_7,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_8,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_9,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_10,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_11,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 1 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KWH3_12,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_1,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_2,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_3,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_4,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_5,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_6,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_7,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_8,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_9,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_10,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_11,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH1_12,  \n  "
	        					             + "       MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_1,  \n  "
	        					               + "     MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_2,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_3,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_4,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_5,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_6,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_7,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_9,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_10,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_11,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH2_12,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_1,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_2,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_3,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_4,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_5,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_6,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_7,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_9,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_10,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_11,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 2 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_KVARH3_12,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_1,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_2,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_3,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_4,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_5,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_6,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_7,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_9,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_10,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_11,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI1_12,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_1,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_2,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_3,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_4,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_5,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_6,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_7,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_9,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_10,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_11,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI2_12,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  1 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_1,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  2 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_2,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  3 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_3,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  4 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_4,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  5 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_5,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  6 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_6,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  7 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_7,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  8 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_8,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF =  9 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_9,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 10 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_10,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 11 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_11,  \n  "
	        					              + "      MAX(CASE WHEN  "+bill_id+" - UMRD_BILLCYC_ID_REF = 12 AND UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN UMRMD_CONSUMPTIONCODE ELSE 0 END) CONS_MDI3_12  \n  "
	        					           + "     FROM tbl_ORC_mrreconcile_data  \n  "
	        					           + "     INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  \n  "
	        					           + "     WHERE UMRMD_METERCATEGORY <> 0   \n  "
	        					           + "     AND UMRMD_UNITSTOBEBILLED > 0   \n  "
	        					           + "     AND CASE WHEN UMRMD_METERCATEGORY = 3 THEN 1 ELSE NVL(UMRMD_CONSUMPTIONCODE,0) END <> 4   \n  "
	        					           + "     AND CASE WHEN UMRMD_METERCATEGORY = 3 THEN 1 ELSE NVL(UMRMD_CONSUMPTIONCODE,0) END <> CASE WHEN UMRMD_METERCATEGORY = 3 THEN -1 ELSE (CASE WHEN NVL(UMRMD_CONSUMPTIONCODE,0) = 6 AND UMRD_BILLCYC_ID_REF =  "+bill_id+" - 1 THEN -1 ELSE 6 END) END   \n  "
	        					           + "     GROUP BY UMRD_CUST_ID_REF   \n  ";
	        					obj_doc.prt_vid_setQuery(queryforInsertion);
	        					if(obj_doc.pbl_bln_executeQuery()){
	        						fordoit = " Process compleated successfully .......  ";
	        					}
	        					else {
	        						fordoit = " Problem in insertion Process Not run successfully .......  ";}
	        						
        						
        						
        						
        						
        						
        					// all work have been doing here end... 	
        					}
        					else {
        						int batchOneMore  = int_batch_no+1;
        						System.out.println(" this process already run against Batch "+int_batch_no+ "\n ");
        						fordoit=" Batch "+int_batch_no+" Have already process please try for "+batchOneMore+" or any other  ";
        					}
        					
        				} 
        				else {
        					fordoit = " Please wait for compleation of all sub division of Batch  "+int_batch_no+"\n " ;
        				}
        				
        				
        				
        				
        				
        			} // month check end here ...  
        			else {
        				fordoit = "Month must be  "+billMonth_Prev+" OR "+billMonth_Pres+"\n So Try again " ;
        				
        			}
        			
        			
					
					
					
				}
		return fordoit;
	}
	

}
