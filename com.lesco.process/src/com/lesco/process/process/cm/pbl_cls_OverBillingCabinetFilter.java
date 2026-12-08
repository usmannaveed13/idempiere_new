package com.lesco.process.process.cm;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;

import org.compiere.process.*;
import org.compiere.util.*;

//org.compiere.apps.cm.pbl_cls_OverBillingCabinetFilter
public class pbl_cls_OverBillingCabinetFilter extends SvrProcess 
{
	/** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo (RtnError, StartWindowFromProcess, refresh / close) */
	protected String doIt() throws Exception
	{
		return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
	}

	int m_int_recID,m_int_UserID, m_int_OU_ID;
	CmProcessInfo m_pi_ProcessInfo;
	String m_ErrorString="";
	int m_int_parentLink = 0;
	pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();
	String str_query;
	
public boolean startProcess(Properties pr,CmProcessInfo pi) //throws Exception
{
	System.out.println("I am process is called from customer metering filter process");
	//CmProcessInfo pi=p.getProcessInfo();
	int int_recID=pi.getRecord_ID();
	int int_tableID=pi.getTable_ID();
	int int_pid=pi.getAD_Process_ID();
	System.out.println("The process ID"+int_pid);
	String str_query = "";
	pbl_cls_CMDocument m_obj_UserDoc = new pbl_cls_CMDocument();
	
	if(int_pid == 1001799)
	{
		try
		{		
			System.out.println("Record ID= "+int_recID);
			System.out.println("table ID= "+int_tableID);
			int int_BatchNo = 0;
			int int_SubDivision = 0, int_billcyc_id = 0;
			String str_CustomerType="";
	
			str_query = " select NVL(batchno,0)||'_'||NVL(subdiv,0)||'_'||NVL(type,'0')||'_'||NVL(BILLCYC,0) from cd_cp_tab1 where mr_cp_tab1_id="+int_recID;
			System.out.println("******* str_query = "+str_query);
			m_obj_UserDoc.prt_vid_setQuery(str_query);
			str_query = m_obj_UserDoc.pbl_bln_executeQuery(1);
			StringTokenizer strTkn = new StringTokenizer(str_query, "_");
			try
			{int_BatchNo=Integer.parseInt(strTkn.nextToken());}
			catch(Exception e){int_BatchNo = 0;}
			try
			{int_SubDivision=Integer.parseInt(strTkn.nextToken());}
			catch(Exception e){int_SubDivision = 0;}
			System.out.println("int_SubDivision is  "+int_SubDivision);
			str_CustomerType=strTkn.nextToken();
			System.out.println("str_CustomerType is  "+str_CustomerType);
			try
			{int_billcyc_id=Integer.parseInt(strTkn.nextToken());}
			catch(Exception e){int_billcyc_id = 0;}
			System.out.println("int_billcyc_id is  "+int_billcyc_id);
			
			if(str_CustomerType.equals("0"))
				str_CustomerType = null;
			
				System.out.println("_____________IN FILTER PROCESS START_____________");
				
				str_query="delete from cd_cp_tab2 where mr_cp_tab1_id = "+ int_recID;
				m_obj_UserDoc.prt_vid_setQuery(str_query);
				m_obj_UserDoc.pbl_bln_executeQuery();
				
				if (int_SubDivision == 0 && int_BatchNo == 0 && int_billcyc_id == 0)			
				{
					str_query = "Delete from cd_cp_tab2 where mr_cp_tab1_id = "+ int_recID;
					m_obj_UserDoc.prt_vid_setQuery(str_query);
					m_obj_UserDoc.pbl_bln_executeQuery();
					pi.refreshWindow(1);
			    	pi.refreshWindow(2); 
					return false;
				}
				str_query=" insert into cd_cp_tab2 (MR_CP_TAB1_ID,DOC_ID, BATCHNO, SUBDIV, TYPE, STATUS, SCHEDULED_DATE, ACTUAL_DATE, MR_DOCS_ID_REF , MR_CP_TAB2_ID, ISSELECTED, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID,SUBMITTEDBY,FINALIZEDBY,TOTAL_CUSTOMERS,ENTERED_RECORDS) "
							+" select " + int_recID +" as MR_CP_TAB1_ID,  "
							+" doc_id,  "
							+" B_NO as batchno, "
							+" OU_CODE as subdiv,	 "
							+" doct_name as type, "
							+" docs_name as status,  "
							+" null as scheduled_date,  "
							+" null ACTUAL_DATE ,  "
							+" DOCS_ID as MR_DOCS_ID_REF,  "
							+" MR_CP_TAB2_ID.nextval,  "
							+" 'N',  "
							+" 'Y', sysdate, 0, sysdate, 0, 0, 0,  "
							+" (SELECT ''||TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 3)||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID =  (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 3)),'') SUBMITTEDBY, "
							+" (SELECT ''||TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 6)||NVL((SELECT NAME FROM AD_USER WHERE AD_USER_ID =  (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 6)),'')  FINALIZEDBY, "
							+"  (SELECT COUNT(*) FROM TBL_DOMESTIC_OVERBILLING_ADJ WHERE b_id_ref =  DOCE_B_ID_REF AND ou_id_ref = DOCE_OU_ID_REF) UMRM_NOOFMRRECORDS, 0 "
							+" from  tbl_doc_entities  "
							+" INNER JOIN TBL_MD_BATCHES ON B_ID = DOCE_B_ID_REF "
							+" INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF "
							+" inner join  tbl_doc_index  on  tbl_doc_entities.doce_doc_id_ref=tbl_doc_index.doc_id  inner join  tbl_doc_status  on  tbl_doc_index.doc_docs_id_ref=tbl_doc_status.docs_id   inner join  tbl_doc_types  on  tbl_doc_index.doc_doct_id_ref=tbl_doc_types.doct_id     "
							+"   ";
				
					if(str_CustomerType != null && int_SubDivision != 0 && int_BatchNo != 0)			
					    str_query+="where  doce_b_id_ref = "+int_BatchNo+ " and doce_ou_id_ref = "+int_SubDivision+ " and doct_name like ('"+str_CustomerType+ "%') and ";
					else if(str_CustomerType != null && int_SubDivision != 0 && int_BatchNo == 0)
						str_query+="where  doce_ou_id_ref = "+int_SubDivision+ " and doct_name like ('"+str_CustomerType+ "%') and ";
					else if(str_CustomerType != null && int_SubDivision == 0 && int_BatchNo != 0)			
						str_query+="where  doce_b_id_ref = "+int_BatchNo+ " and doct_name like ('"+str_CustomerType+ "%') and ";
					else if(str_CustomerType != null && int_SubDivision == 0 && int_BatchNo == 0)			
						str_query+="where   doct_name like ('"+str_CustomerType+ "%') and ";
					else if(str_CustomerType == null && int_SubDivision != 0 && int_BatchNo != 0)			
						str_query+="where  doce_b_id_ref = "+int_BatchNo+ " and doce_ou_id_ref ="+int_SubDivision+ " and ";
					else if(str_CustomerType == null && int_SubDivision != 0 && int_BatchNo == 0)			
						str_query+="where   doce_ou_id_ref = "+int_SubDivision+ " and  ";
					else if(str_CustomerType == null && int_SubDivision == 0 && int_BatchNo != 0)			
						str_query+="where  doce_b_id_ref = "+int_BatchNo+ " and  ";
					
					
	
				str_query+=" DOCE_CUST_ID_REF = 0 and DOCE_CONSUMERNO = 0 and doc_billcyc_id_ref = 82 "+
						    " and DOCT_ID = 136 and DOCS_ID IN(1,2,3,4,5,6,7,17,58 )  "+
							" and ( doc_ou_id_ref in "+
							" (SELECT ou_id FROM tbl_md_operationunits ou "+
							" WHERE ''||ou_code like "+
							" (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code="+pi.getAD_Org_ID()+") ) " +
							" OR (doc_ou_id_ref in  "+
							"(SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code in  (SELECT REPLACE(''||OUS_SUBSET,'0','_') FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = "+pi.getAD_Org_ID()+"))) ))";
	
				 System.out.println("Select Query is "+str_query);
				 m_obj_UserDoc.prt_vid_setQuery(str_query);
	  			 m_obj_UserDoc.pbl_bln_executeQuery();
				
						
				 
				str_query="delete from cd_cp_tab3 where mr_cp_tab1_id = "+ int_recID;
				m_obj_UserDoc.prt_vid_setQuery(str_query);
				m_obj_UserDoc.pbl_bln_executeQuery();
				str_query="insert into cd_cp_tab3 (GENERATE_PRE_ENTER,KEYPUNCH_MR,IMPORT_SOFTCOPY,VIEW_DETAILS,FINALIZE_MR,ALLOW_EDIT,ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,MR_CP_TAB3_ID,BTNSTS,MR_CP_TAB1_ID) "+
							"values ('','','','','','','Y',sysdate,0,sysdate,0,0,0,mr_cp_tab3_id.nextval ,0,"+int_recID+")";
				m_obj_UserDoc.prt_vid_setQuery(str_query);
				m_obj_UserDoc.pbl_bln_executeQuery();
	     
				pi.refreshWindow(1);
				pi.refreshWindow(2);
				return true;//"Filterd successfully";
			
			
		}
		catch(Exception e)
		{
			System.out.println("Error in filtering");
			e.printStackTrace();
		}
		   pi.refreshWindow(1);
		      pi.refreshWindow(2);
		return false;
	}
	
	
	return true;
}

protected String legacyDoIt() throws Exception 
{
	int int_pid;
	m_pi_ProcessInfo = new CmProcessInfo(getProcessInfo()); // iDempiere: was getProcessInfo()
	int_pid=m_pi_ProcessInfo.getAD_Process_ID();
	m_int_recID=m_pi_ProcessInfo.getRecord_ID();
	m_int_UserID = m_pi_ProcessInfo.getAD_User_ID();
	m_int_OU_ID = m_pi_ProcessInfo.getAD_Org_ID(); //Logged in User OU_ID
	
	String str_string1 = "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = "+m_int_UserID;
	try
	{
		pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();
		cmdoc_doc.prt_vid_setQuery(str_string1);
		m_int_OU_ID = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));		
	}
	catch(Exception ex)
	{
		m_int_OU_ID = 0;
	}
	System.out.println("m_int_UserID = "+m_int_UserID);
	System.out.println("m_int_OU_ID = "+m_int_OU_ID);
	// TODO Auto-generated method stub
	if(int_pid == 1001799)
	{
		startProcess(getCtx(), m_pi_ProcessInfo); // iDempiere: was getProcessInfo()
		return "";
	}
	String str_query = "SELECT DOC_DOCS_ID_REF,DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM CD_CP_TAB2 INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = CD_CP_TAB2.DOC_ID WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+"";
	cmdoc_doc.prt_vid_setQuery(str_query);
	int int_docs_id = 0,int_doct_id=0,int_doc_id=0;
	try
	{
		int_docs_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
	}
	catch (Exception ex)
	{}
	try
	{
		int_doct_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
	}
	catch (Exception ex)
	{}
	try
	{
		int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(3));
	}
	catch (Exception ex)
	{}
	
	
	if(int_pid == 1001801)// keypunch
	{
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_LOAD_CABINETDATA("+int_doc_id+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: Reconcilation Failure\n"+str_return;
		}
		else
		{
			m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
			return "StartWindowFromProcess: " + pbl_str_showWindow("Keypunch Over Billing Cabinet Decision Data");
		}
	}
	if(int_pid == 1001807)// finalize
	{
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_FINALIZE_CABINETDATA("+int_doc_id+","+ m_int_UserID +","+ m_int_OU_ID+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: Finalization Failure\n"+str_return;
		}
		else
		{
			return "Document Finalized Successfully";
		}
	}
	if(int_pid == 1001803)// view detail
	{
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_VIEWDETAIL_CABINETDATA("+int_doc_id+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: View Detail Failure\n"+str_return;
		}
		else
		{
			m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
			return "StartWindowFromProcess: " + pbl_str_showWindow("Keypunch Over Billing Cabinet Decision Data");
		}
		
	}
	if(int_pid == 1001805)// allow edit
	{
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_ALLOWEDIT_CABINETDATA("+int_doc_id+","+ m_int_UserID +","+ m_int_OU_ID+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: Allow Edit Failure\n"+str_return;
		}
		else
		{
			return "Document Edited Successfully";
		}
	}
	if(int_pid == 1001809)// save
	{
//		str_query = "SELECT ACR_DOC_ID_REF FROM CD_K_TAB1 WHERE MR_K_TAB1_ID = "+m_int_recID;
//		cmdoc_doc.prt_vid_setQuery(str_query);
//		int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)); 
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_SAVE_CABINETDATA("+m_int_recID+","+ m_int_UserID +","+ m_int_OU_ID+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: Save Failure\n"+str_return;
		}
		else
		{
			return "Document Saved Successfully";
		}
	}
	if(int_pid == 1001811)// submit
	{
//		str_query = "SELECT ACR_DOC_ID_REF FROM CD_K_TAB1 WHERE MR_K_TAB1_ID = "+m_int_recID;
//		cmdoc_doc.prt_vid_setQuery(str_query);
//		int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)); 
		String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_SUBMIT_CABINETDATA("+m_int_recID+","+ m_int_UserID +","+ m_int_OU_ID+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: Submission Failure\n"+str_return;
		}
		else
		{
			m_pi_ProcessInfo.setCloseWindow();
			return "Document Submitted Successfully";
		}
	}
	return "";
}

public String pbl_str_showWindow(String p_str_name)
{

		ResultSet rst_rsFilter;
		Statement stm_st=DB.createStatement();
		int int_windowid=0;

		String str_q="select ad_window_id from ad_window where name='"+p_str_name+"'";
		try
		{
			rst_rsFilter=stm_st.executeQuery(str_q);
			if (rst_rsFilter.next())
			{
				int_windowid=rst_rsFilter.getInt("ad_window_id");
				System.out.println("window id\t="+int_windowid);
				rst_rsFilter.close();
				stm_st.close();
				return "" + int_windowid;

			}
			else
			{
				System.out.println("Invalid Window ID (CMStateManager)");
				rst_rsFilter.close();
				stm_st.close();
				return "";
			}

		}catch(Exception e){System.out.println("Error in DB connection in ************ showWindow(String name)");return "";}

	//	boolean bln_ok=MRPE.initWindow(int_windowid,null);
	//	if(!bln_ok) System.out.println("Error in window showing in CMStatemanager.showWindow()");
	//	MRPE.pack();
	//	AEnv.showCenterScreen(MRPE);


}//end of showWindow


@Override
protected void prepare() {
	// TODO Auto-generated method stub
	
}

}