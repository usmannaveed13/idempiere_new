package com.lesco.process.process.cm;
import org.compiere.process.*;
import org.compiere.util.*;

import java.sql.*;
import java.util.*;
import java.util.Date;

import org.compiere.util.*;

/**
 * Port of Compiere <code>org.compiere.apps.cm.CMStateManager</code> (E:\cm\CMStateManager.java, copied unchanged except the lines marked
 * "iDempiere:"): the buttons of MR Control Panel (1000208), MR Keypunch (1000210), MR Pre-Enter (1000209), MR View Details (1000211) and
 * LOAD FACTOR ENTRY (1000882). One class, branch by AD_Process_ID, same SQL / functions / transactions as Compiere.
 * <p>
 * iDempiere changes: {@link #doIt()} wraps Compiere's doIt ({@link #legacyDoIt()}); Compiere's ProcessInfo window calls go through
 * {@link CmProcessInfo} ("RtnError:" = error, "StartWindowFromProcess:" = open the window, refreshWindow / setCloseWindow); View Details
 * (1000126) uses {@link com.lesco.process.util.cm.MrViewDetail}; the MS Access soft copy (Import Softcopy 1000125, "Generate soft copy"
 * of Proceed 1000129) cannot run on a web server (JDBC-ODBC + file chooser on the user's PC) and is refused before anything is changed.
 */
public class CMStateManager extends SvrProcess
{

int m_int_recID,m_int_UserID, m_int_OU_ID;
CmProcessInfo m_pi_ProcessInfo; // iDempiere: was Compiere ProcessInfo
String m_ErrorString="";
int m_int_parentLink = 0;
pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();
String str_query;

public static final int PROCESS_VIEW_DETAILS = 1000126;
public static final int PROCESS_IMPORT_SOFTCOPY = 1000125;
public static final int PROCESS_PROCEED = 1000129;
public static final int PROCESS_KEYPUNCH = 1000124;

/** iDempiere: runs Compiere's doIt and converts its result (see CmProcessInfo) */
protected String doIt() throws Exception
{
	int pid = getProcessInfo().getAD_Process_ID();
	int recID = CmProcessInfo.headerId(getProcessInfo()); // iDempiere: header id in both views
	if (log.isLoggable(java.util.logging.Level.INFO))
		log.info("pid=" + pid + " Record_ID=" + recID + " user=" + getAD_User_ID());
	if (pid == PROCESS_VIEW_DETAILS)
		return viewDetails(recID);
	if (pid == PROCESS_IMPORT_SOFTCOPY)
		throw new org.adempiere.exceptions.AdempiereException("Import Softcopy reads an MS Access file from the user's PC (JDBC-ODBC): "
				+ "not available in the web version. Use the MR Keypunch import buttons.");
	if (pid == PROCESS_PROCEED && "Y".equals(DB.getSQLValueStringEx(null, "SELECT GENERATE_SOFT_COPY FROM MR_PE_TAB3 WHERE MR_PE_ID = ?", recID)))
		throw new org.adempiere.exceptions.AdempiereException("Generate Soft Copy writes an MS Access file on the user's PC (JDBC-ODBC): "
				+ "not available in the web version. Untick it (Print Pre-enter only).");
	String result;
	try
	{
		result = legacyDoIt();
	}
	finally
	{
		pbl_cls_Document.pbl_stc_vid_closeOpen();
	}
	String[] emptyTables = null;
	if (pid == PROCESS_KEYPUNCH && result != null && result.trim().startsWith(CmProcessInfo.START_WINDOW))
		emptyTables = keypunchEmptyTable();
	if (result != null && result.trim().equals(CmProcessInfo.START_WINDOW + " " + pbl_str_showWindow("LOAD FACTOR ENTRY"))
			&& m_pi_ProcessInfo.getWindowRecID() <= 0)
		loadFactorWindowRecID(); // Compiere opened LOAD FACTOR ENTRY without a record id (m_int_parentLink still 0)
	return m_pi_ProcessInfo.finish(result, emptyTables);
}

/** iDempiere: View Details (1000126), see MrViewDetail */
private String viewDetails(int filterId)
{
	com.lesco.process.util.cm.MrViewDetail.Target t = com.lesco.process.util.cm.MrViewDetail.prepare(filterId);
	int windowId = com.lesco.process.util.cm.MrViewDetail.windowId(t.window);
	if (windowId <= 0)
		throw new org.adempiere.exceptions.AdempiereException("Window '" + t.window + "' not found.");
	com.lesco.process.util.BillInstalmentWindow.open(windowId, t.firstTable, t.keyColumn, t.id, t.emptyTables);
	return "";
}

/** iDempiere: keypunch rows go to MR_K_TAB2 (General, doc type 4) or MR_MDI_K_TAB4: the other tab is opened empty without a scan */
private String[] keypunchEmptyTable()
{
	int doct = DB.getSQLValue(null, "SELECT MIN(d.DOC_DOCT_ID_REF) FROM MR_CP_TAB2 t2 JOIN TBL_DOC_INDEX d ON d.DOC_ID = t2.DOC_ID "
			+ "WHERE t2.ISSELECTED = 'Y' AND t2.MR_CP_TAB1_ID = ?", m_int_recID);
	if (doct <= 0)
		return null;
	return new String[] { doct == 4 ? "MR_MDI_K_TAB4" : "MR_K_TAB2" };
}

/** iDempiere: LOAD FACTOR ENTRY opened on the newest MR_LF_TAB0 row of the ticked document */
private void loadFactorWindowRecID()
{
	int id = DB.getSQLValue(null, "SELECT MAX(MR_LF_TAB0_ID) FROM MR_LF_TAB0 WHERE ACR_DOC_ID_REF = (SELECT MIN(DOC_ID) FROM MR_CP_TAB2 "
			+ "WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID = ?)", m_int_recID);
	if (id > 0)
		m_pi_ProcessInfo.setWindowRecID(id);
}

/** Compiere doIt (E:\cm\CMStateManager.java line 29), unchanged except m_pi_ProcessInfo */
protected String legacyDoIt() throws Exception
{

	int int_pid;

	System.out.println("Class CMStateManager started ........");

	m_pi_ProcessInfo = new CmProcessInfo(getProcessInfo()); // iDempiere: was getProcessInfo()
	int_pid=m_pi_ProcessInfo.getAD_Process_ID();
	m_int_recID=m_pi_ProcessInfo.getRecord_ID();
	m_int_UserID = m_pi_ProcessInfo.getAD_User_ID();
	m_int_OU_ID = m_pi_ProcessInfo.getAD_Org_ID(); //Logged in User OU_ID

	String str_string1 = " SELECT UUSR_OU_ID_REF FROM TBL_USERS  WHERE UUSR_ID = "+m_int_UserID +" AND " +
	 					 " uusr_doc_id_ref = (select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = "+m_int_UserID+")";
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

	if(int_pid == 1000123)//generate pre-enter
	{
		System.out.println("_____________IN GENERATE PRE-ENTER START_____________");

		pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();
		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Pre-enter generation failure";
		}
		if (cmdoc_doc != null)
		{
			if (pbl_bln_generateMRPreEnter(cmdoc_doc, m_int_recID))
			{
			   //CMClientChecks.int_stk_counter=0;
			   cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			   m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
			   return "StartWindowFromProcess: " + pbl_str_showWindow("MR Pre-Enter");
			}
			else
			{
				System.out.println("Preenter not generated");
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				return "RtnError: "+"Preenter not generated successfully";
			}
		}
		else
			return "Document not created";
	}
	else if(int_pid == 1000124)//keypunch mr
	{
		System.out.println("In keypunch mr process name");

		String names[]=new String[1];
		names[0]="mr_cp_tab2";
		pbl_cls_CMDocument cmdoc_doc=new pbl_cls_CMDocument();

		String str_query = "SELECT DOC_DOCS_ID_REF,DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM MR_CP_TAB2 INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+"";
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
		if (int_docs_id == 3 || int_docs_id == 6)
			return "RtnError: Invalid Document Status (Filter Again)!";

		if(int_doct_id == 135)
		{
			String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_LOAD_LOADFACTOR("+int_doc_id+") }");
			if(!str_return.equals("1"))
			{
				System.out.println("MR not Reconcile");
				return "RtnError: Reconcilation Failure\n"+str_return;
			}
			else
			{
				m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
				return "StartWindowFromProcess: " + pbl_str_showWindow("LOAD FACTOR ENTRY");
			}
		}
		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Keypunch form openning failure";
		}



		if (cmdoc_doc != null)
		{
			if (pbl_bln_generateDataForMRKeypunch(cmdoc_doc))
			{
				//CMClientChecks.int_stk_counter=0;
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
				return "StartWindowFromProcess: " + pbl_str_showWindow("MR Keypunch");
			}
			else
			{
					cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
					return "RtnError: "+"Keypunch form openning failure";
			}
		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000125)//import softcopy
	{
		System.out.println("In import softcopy process name");

//		String names[]=new String[1];   // 02-10-2009
//		names[0]="mr_cp_tab2";		    // 02-10-2009

		int int_batch_no=-1,int_subdiv=-1,int_doc_id=0,int_doc_status=0;
		String str_doc_type="",str_query="";

		pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();

		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			return "RtnError: "+"Error in importing document";
		}
		if (cmdoc_doc != null)
		{
			while (cmdoc_doc.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
				{
					System.out.println("in while ");
					if(cmdoc_doc.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED"))
						if (cmdoc_doc.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||cmdoc_doc.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
						{
							try
							{
								if (cmdoc_doc.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID"))
									int_doc_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("mr_cp_tab2","DOC_ID"));
								else
								{
									int_doc_id = -1;
									System.out.println("Import Soft copy doIt()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not valid");return "Invalid document ";
								}
							}
							catch(Exception e)
							{
								System.out.println("Import Soft copy doIt()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not valid");return "Invalid document ";
							}

							str_query="SELECT distinct doct_name,doc_docs_id_ref,doce_ou_id_ref,doce_b_id_ref FROM tbl_doc_types  inner join tbl_doc_index on doct_id = doc_doct_id_ref inner join tbl_doc_entities on doc_id = doce_doc_id_ref WHERE doc_id = "+int_doc_id+" ";

							cmdoc_doc.prt_vid_setQuery(str_query);
							try
							{
								str_doc_type = cmdoc_doc.pbl_bln_executeQuery(1);
								int_doc_status= Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
								int_subdiv = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(3));
								int_batch_no = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(4));
							}
							catch(Exception e)
							{
								System.out.println("pbl_vid_generateMRPreEnter()---->Document status of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not valid");return "Invalid document status";
							}
							break;
						}//end of if

				}//end of while loop

		}//end of if of document isnot null
		else
			return "Document not created";

		if (int_doc_status != 4)
		{
			return "RtnError: "+"Invalid document status. It cannot be imported";
		}

		pbl_cls_ImportSoftCopy obj_ImportSoftCopy= new  pbl_cls_ImportSoftCopy(int_doc_id,int_batch_no,int_subdiv,str_doc_type);

		if (obj_ImportSoftCopy.pbl_bln_SaveData())
		{
			str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
			str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",0,'Impoerted Softcopy',5,5)";
			cmdoc_doc.prt_vid_setQuery(str_query);
			if (cmdoc_doc.pbl_bln_executeQuery())
				System.out.println("Successfull\t"+	str_query);
			else
				System.out.println("Unsuccessfull\t"+	str_query);
			str_query = "update tbl_doc_index set DOC_DOCS_ID_REF = 5 where DOC_ID = "+ int_doc_id;
			cmdoc_doc.prt_vid_setQuery(str_query);
			if (cmdoc_doc.pbl_bln_executeQuery())
				System.out.println("Successfull\t"+	str_query);
			else
				System.out.println("Unsuccessfull\t"+	str_query);

			return "document imported successfully";
		}
		else
        {
			return "RtnError: "+"document not imported successfully";
        }
	}
	
	else if(int_pid == 1000126)//view details  
	{
		System.out.println("In view details process name");
//
//		String names[]=new String[1];   02-10-2009
//		names[0]="mr_cp_tab2";			02-10-2009

		cmdoc_doc= new pbl_cls_CMDocument();

		str_query = "SELECT TBL_DOC_INDEX.DOC_ID AS DOC_ID, DOC_DOCT_ID_REF FROM MR_CP_TAB2 " +
				"INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+"";

		if (cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB0",str_query))
		{
			int int_doct_id = 0, int_doc_id = 0;
			if (cmdoc_doc.pbl_bln_isNextRowAvailable("MR_CP_TAB0"))
			{
				try
				{
					int_doc_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MR_CP_TAB0","DOC_ID"));
				}
				catch(Exception e)
				{
					int_doc_id = 0;
				}
				try
				{
					int_doct_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MR_CP_TAB0","DOC_DOCT_ID_REF"));
				}
				catch(Exception e)
				{
					int_doct_id = 0;
				}
				if(int_doct_id == 135)
				{
					String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_VIEWDETAIL_LOADFACTOR("+int_doc_id+") }");
					if(!str_return.equals("1"))
					{
						System.out.println("MR Load Factor View Detail Problem");
						return "RtnError: MR Load Factor View Detail Problem\n"+str_return;
					}
					else
					{
						m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
						return "StartWindowFromProcess: " + pbl_str_showWindow("LOAD FACTOR ENTRY");
					}
				}
			}
		}

		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Keypunch form openning failure";
		}

		if (cmdoc_doc != null)
		{

			if (pbl_bln_viewDetail(cmdoc_doc))
			{
				//CMClientChecks.int_stk_counter=0;
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				m_pi_ProcessInfo.setWindowRecID(m_int_parentLink);
				return "StartWindowFromProcess: " + pbl_str_showWindow("MR View Details");
			}
			else
            {
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
                return "RtnError: "+"Error in viewing detail";
            }
		}
		else
        {
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Document not created";
        }

	}
	else if(int_pid == 1000127)//finalize mr
	{
		System.out.println("In finalize mr process name");
		int int_count = 0 ;

//		String names[]=new String[1];     02-10-2009
//		names[0]="mr_cp_tab2";            02-10-2009

		cmdoc_doc= new pbl_cls_CMDocument();
		str_query = "SELECT DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID, DOC_CURRENTVERSION FROM MR_CP_TAB2 \n"
			+" INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID \n"
			+" WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID = "+m_int_recID;

		cmdoc_doc.prt_vid_setQuery(str_query);
		int doct_id=0,doc_id=0,b_id_ref=0,ou_id_ref=0,billcyc_id_ref=0,doc_version=0;
		try
		{
			doct_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex){}
		try
		{
			doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
		}
		catch(Exception ex){}
		try
		{
			doc_version = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(3));
		}
		catch(Exception ex){}

		str_query = "SELECT DOCE_B_ID_REF, DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = "+doc_id;
		cmdoc_doc.prt_vid_setQuery(str_query);

		try
		{
			b_id_ref = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex){}
		try
		{
			ou_id_ref = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
		}
		catch(Exception ex){}



		str_query = "SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1";
		cmdoc_doc.prt_vid_setQuery(str_query);

		try
		{
			billcyc_id_ref = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex){}
		

		if(doct_id == 135)
		{
		  if ( m_int_UserID != 0 ){	
			cmdoc_doc.prt_vid_setQuery(" SELECT COUNT(*)  " +
					"  FROM TBL_ALLOW_MR_TRANS WHERE MRA_FINAL_LF = 1 " +
					"AND MRA_USR_ID = "+m_int_UserID+"  ") ;
			
			int_count =  Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			
			if (int_count == 0)
			{ 
				return "RtnError: You are not Allowed to Finalize 80% LOAD FACTOR EXEMPTION OF Agriculture MR";
			}
		  }
			
//			if (!(m_int_UserID == 0
//					|| m_int_UserID == 1001522
//					|| m_int_UserID == 1002044
//					|| m_int_UserID == 1000890
//					|| m_int_UserID == 1000862 
//					|| m_int_UserID == 1001656 
//					|| m_int_UserID == 1000863 
//					|| m_int_UserID == 1002741 
//					|| m_int_UserID == 1001655
//					|| m_int_UserID == 1001524
//					|| m_int_UserID == 1001522
//					|| m_int_UserID == 1012891
//					|| m_int_UserID == 1002550
//					|| m_int_UserID == 1002585
//					|| m_int_UserID == 1009150
//					|| m_int_UserID == 1002548
//					|| m_int_UserID == 1002551
//					|| m_int_UserID == 1000778
//					|| m_int_UserID == 1015544
//					|| m_int_UserID == 1000740 
//					|| m_int_UserID == 1004377
//					|| m_int_UserID == 1001523
//					|| m_int_UserID == 1017477
//					|| m_int_UserID == 1013074
//					))
//			{ 
//				return "RtnError: You are not Allowed to Finalize 80% LOAD FACTOR EXEMPTION OF Agriculture MR";
//			}
			System.out.println("{ ? = call FNC_FINALIZE_LOADFACTOR("+doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }");
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_FINALIZE_LOADFACTOR("+doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }"))
			{
				return "RtnError: "+"Document Finalization Failure";
			}
			return "Document Finalized Successfully";
		}
	if ( m_int_UserID != 0 ){
		if (doct_id == 4)
		{
		 		
			cmdoc_doc.prt_vid_setQuery(" SELECT COUNT(*)  " +
					"  FROM TBL_ALLOW_MR_TRANS WHERE MRA_FINAL_GEN = 1 " +
					"AND MRA_USR_ID = "+m_int_UserID+"  ") ;
			
			int_count =  Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			
			if (int_count == 0)
				return "RtnError: You are not Allowed to Finalize MR";
		 
//		if (!((m_int_UserID == 0
//				|| m_int_UserID == 1006439
//				|| m_int_UserID == 1001522
//				|| m_int_UserID == 1001913
//				|| m_int_UserID == 1001914
//				//|| m_int_UserID == 1000749
//				|| m_int_UserID == 1002585
//				|| m_int_UserID == 1012891
//				|| m_int_UserID == 1000648
//				|| m_int_UserID == 1000879
//				|| m_int_UserID == 1000884
//				|| m_int_UserID == 1000646
//				|| m_int_UserID == 1000740
//				|| m_int_UserID == 1000678
//				|| m_int_UserID == 1000666
//				|| m_int_UserID == 1000667
//				|| m_int_UserID == 1002550
//				|| m_int_UserID == 1002551
//				|| m_int_UserID == 1002553
//				|| m_int_UserID == 1002548
//				|| m_int_UserID == 1003351
//				|| m_int_UserID == 1002548 || m_int_UserID == 1002551 || m_int_UserID == 1002553
//				|| m_int_UserID == 1001524 || m_int_UserID == 1001523 || m_int_UserID == 1000778
//				|| m_int_UserID == 1007715
//				|| m_int_UserID == 1008054 || m_int_UserID == 1007896 || m_int_UserID == 1007895 || m_int_UserID == 1009150
//				|| m_int_UserID == 1015544
//				|| m_int_UserID == 1000740 || m_int_UserID == 1004377
//				|| m_int_UserID == 1017477
//				|| m_int_UserID == 1013074
//				)))
//			return "RtnError: You are not Allowed to Finalize MR";
		}
		else
		{
//		if (!((m_int_UserID == 0 || m_int_UserID == 1001522 || m_int_UserID == 1006439 || m_int_UserID == 1000890 || m_int_UserID == 1000740 || m_int_UserID == 1000678 || m_int_UserID == 1000667 || m_int_UserID == 1000666 || m_int_UserID == 1002550 || m_int_UserID == 1002551
//				 || m_int_UserID == 1000659 || m_int_UserID == 1001656 || m_int_UserID == 1002741 || m_int_UserID == 1001655 || m_int_UserID == 1001654
//				 || m_int_UserID == 1002548 || m_int_UserID == 1002551 || m_int_UserID == 1002553
//				 || m_int_UserID == 1000862 || m_int_UserID == 1001656 || m_int_UserID == 1000863 || m_int_UserID == 1002741 || m_int_UserID == 1001655 || m_int_UserID == 1009150
//				 || m_int_UserID == 1002585 || m_int_UserID == 1000740
//				 )))
			
			cmdoc_doc.prt_vid_setQuery(" SELECT COUNT(*)  " +
					"  FROM TBL_ALLOW_MR_TRANS WHERE MRA_FINAL_MDI = 1 " +
					"AND MRA_USR_ID = "+m_int_UserID+"  ") ;
            int_count =  Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			
			if (int_count == 0)
		     return "RtnError: You are not Allowed to Finalize MR";
		 }
		
	}	



//		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX "
//					+" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_rEF = 0 "
//					+" WHERE DOC_DOCT_ID_REF = 135 "
//					+" AND DOC_DOCS_ID_REF <> 6 "
//					+" AND DOC_BILLCYC_ID_rEF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) "
//					+" AND (DOCE_B_ID_REF, DOCE_OU_ID_REF) =  "
//					+" (SELECT DOCE_B_ID_REF, DOCE_OU_ID_REF FROM TBL_DOC_INDEX "
//					+" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_rEF = 0 "
//					+" WHERE DOC_ID = "+doc_id+")";

		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX "
			+" INNER JOIN TBL_MRLOADFACTOR_EXEMPTION ON UMRLFE_DOC_ID_REF = DOC_ID AND UMRLFE_VERSION = DOC_CURRENTVERSION "
			+" INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRLFE_CUST_ID_REF "
			+" WHERE DOC_DOCT_ID_REF = 135 "
			+" AND DOC_DOCS_ID_REF <> 6 "
			+" AND DOC_BILLCYC_ID_rEF = "+billcyc_id_ref
			+" AND CUST_B_ID_REF = "+b_id_ref
			+" AND CUST_OU_ID_REF = "+ou_id_ref;
		int int_counter=0;
		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			int_counter = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex)
		{
			int_counter = 0;
		}

		if (int_counter > 0)
		{
			return "RtnError: Please Finalize Load Factor Exemption Document First!";
		}
		str_query = "SELECT DOC_DOCS_ID_REF FROM MR_CP_TAB2 INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+"";
		cmdoc_doc.prt_vid_setQuery(str_query);
		int int_docs_id = 0;
		try
		{
			int_docs_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch (Exception ex)
		{}
		if (int_docs_id != 3)
			return "RtnError: Invalid Document Status (Filter Again)!";


		str_query = "SELECT DOC_ID FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+"";
		cmdoc_doc.prt_vid_setQuery(str_query);
//		int doc_id =0;
//		try
//		{
//			doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
//		}
//		catch(Exception ex){}
		if (doc_id > 0)
		{
			str_query = "SELECT COUNT(*) FROM ( \n"
					+"	SELECT DOC_ID,UMRD_CUST_ID_REF,UMRMD_SETNO ,UMRMD_METERCATEGORY, COUNT(*) \n"
					+"	FROM TBL_MRDETAIL \n"
					+"	INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND DOC_CURRENTVERSION = UMRD_VERSION \n"
					//+"	INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 \n"
					+"	INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n"
					+"	WHERE DOC_ID = "+doc_id+" \n"
					+"	GROUP BY DOC_ID,UMRD_CUST_ID_REF,UMRMD_SETNO ,UMRMD_METERCATEGORY \n"
					+"	HAVING COUNT(*)>1)";
			cmdoc_doc.prt_vid_setQuery(str_query);
			try
			{
				if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
				{
					return "RtnError: Finalize Failure. Unexpcted Error 99801";
				}
			}
			catch(Exception ex){}


			str_query = "SELECT COUNT(*) FROM \n"
						+"	(SELECT * FROM  \n"
						+"		(SELECT COUNT(*) MR_RECORDS FROM TBL_DOC_INDEX \n"
						+"		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
						+"		INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n"
						+"		WHERE DOCE_CUST_ID_REF = 0 \n"
						+"		AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +") \n"
						+"		AND DOC_DOCT_ID_REF = (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") \n"
						+"		AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)) \n"
						+"		INNER JOIN  \n"
						+"		(SELECT COUNT(*) MASTER_RECORDS FROM TBL_MD_CUSTOMERS \n"
						+"		WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +")\n"
						+" 		AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1 \n"
						+" 		   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2 \n"
						+" 		   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END \n"
						+"		AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON 1=1 \n"
						+"		INNER JOIN (SELECT COUNT(*) SAME_RECORDS FROM \n"
						+"			(SELECT UMRD_CUST_ID_REF FROM TBL_DOC_INDEX  \n"
						+"			INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
						+"			INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID  \n"
						+"			WHERE DOCE_CUST_ID_REF = 0  \n"
						+"			AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +") \n"
						+"			AND DOC_DOCT_ID_REF = (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +")  \n"
						+"			AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)) \n"
						+"			INNER JOIN   \n"
						+"			(SELECT CUST_ID FROM TBL_MD_CUSTOMERS \n"
						+"			WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +") \n"
						+"			AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1 \n"
						+"									   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2  \n"
						+"									   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END \n"
						+"			AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON CUST_ID=UMRD_CUST_ID_REF  \n"
						+"		) ON 1=1 \n"
						+"	) WHERE MR_RECORDS <> MASTER_RECORDS \n"
						+"    OR MR_RECORDS <> SAME_RECORDS \n"
						+"    OR SAME_RECORDS <> MASTER_RECORDS \n";

			str_query = "SELECT COUNT(*) FROM \n"
				+"	(SELECT * FROM  \n"
				+"		(SELECT COUNT(*) MR_RECORDS FROM TBL_DOC_INDEX \n"
				+"		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
				+"		WHERE DOC_ID = "+ doc_id +" \n"
				+"		AND DOC_BILLCYC_ID_REF = "+ billcyc_id_ref +") \n"
				+"		INNER JOIN  \n"
				+"		(SELECT COUNT(*) MASTER_RECORDS FROM TBL_MD_CUSTOMERS \n"
				+"		WHERE CUST_B_ID_REF = "+ b_id_ref +" AND CUST_OU_ID_REF = "+ ou_id_ref +" \n"
				+" 		AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1 \n"
				+" 		   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2 \n"
				+" 		   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END \n"
				+"		AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON 1=1 \n"
				+"		INNER JOIN (SELECT COUNT(*) SAME_RECORDS FROM \n"
				+"			(SELECT UMRD_CUST_ID_REF FROM TBL_DOC_INDEX  \n"
				+"			INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
				+"			WHERE DOC_ID = "+ doc_id +") \n"
				+"			INNER JOIN   \n"
				+"			(SELECT CUST_ID FROM TBL_MD_CUSTOMERS \n"
				+"			WHERE CUST_B_ID_REF = "+ b_id_ref +" AND CUST_OU_ID_REF = "+ ou_id_ref +" \n"
				+"			AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1 \n"
				+"									   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2  \n"
				+"									   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END \n"
				+"			AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON CUST_ID=UMRD_CUST_ID_REF  \n"
				+"		) ON 1=1 \n"
				+"	) WHERE MR_RECORDS <> MASTER_RECORDS \n"
				+"    OR MR_RECORDS <> SAME_RECORDS \n"
				+"    OR SAME_RECORDS <> MASTER_RECORDS \n";

			cmdoc_doc.prt_vid_setQuery(str_query);
			try
			{
				if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) == 1)
					return "RtnError: "+"Error in Finalizing Document (Master Customers and MR Customers are not Same Please Revise MR)";
			}
			catch(Exception ex){}


		}

		str_query = "SELECT COUNT(*) FROM \n"
			+" 		(SELECT UMRMD_CMD_METER_ID_REF,UMRMD_PREVIOUSREADING FROM TBL_MRDETAIL \n"
			+" 		INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND DOC_CURRENTVERSION = UMRD_VERSION \n"
			+" 		INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n"
			+" 		WHERE UMRD_DOC_ID_REF = "+doc_id+") \n"
			+" INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_METER_ID = UMRMD_CMD_METER_ID_REF \n"
			+" WHERE CMD_PRESENTREADING <> UMRMD_PREVIOUSREADING AND CMD_METERSTATUS >= 0 \n";
		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Finalize Failure. Provisional Reconciliation Required";
			}
		}
		catch(Exception ex){}

		str_query = "SELECT COUNT(*) FROM \n"
		+" (SELECT  \n"
		+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_KWH, \n"
		+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 1 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_KWH, \n"
		+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_KVARH,  \n"
		+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 2 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_KVARH, \n"
		+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_MDI,  \n"
		+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 3 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_MDI \n"
		+" FROM TBL_DOC_INDEX  \n"
		+" 		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
		+" 		INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n"
		+" 		INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_METER_ID = UMRMD_CMD_METER_ID_REF \n"
		+" 		INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID  \n"
		+" 		WHERE DOCE_CUST_ID_REF = 0 \n"
		+" 		AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+doc_id+") \n"
		+" 		AND DOC_DOCT_ID_REF = (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+")  \n"
		+" 		AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) \n"
		+"		AND CMD_METERSTATUS >= 0 \n"
		+" ) \n"
		+" WHERE MR_TOTAL_KWH <> MASTER_TOTAL_KWH \n"
		+" OR MR_TOTAL_KVARH <> MASTER_TOTAL_KVARH \n"
		+" OR   MR_TOTAL_MDI <> MASTER_TOTAL_MDI ";

		str_query = "SELECT COUNT(*) FROM \n"
			+" (SELECT  \n"
			+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_KWH, \n"
			+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 1 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_KWH, \n"
			+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_KVARH,  \n"
			+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 2 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_KVARH, \n"
			+" NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_PREVIOUSREADING END),0) MR_TOTAL_MDI,  \n"
			+" NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 3 THEN CMD_PRESENTREADING    END),0) MASTER_TOTAL_MDI \n"
			+" FROM TBL_DOC_INDEX  \n"
			+" 		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
			+" 		INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n"
			+" 		INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_METER_ID = UMRMD_CMD_METER_ID_REF \n"
			+" 		WHERE DOC_ID = "+doc_id+"  \n"
			+" 		AND DOC_BILLCYC_ID_REF = "+ billcyc_id_ref +" \n"
			+"		AND CMD_METERSTATUS >= 0 \n"
			+" ) \n"
			+" WHERE MR_TOTAL_KWH <> MASTER_TOTAL_KWH \n"
			+" OR MR_TOTAL_KVARH <> MASTER_TOTAL_KVARH \n"
			+" OR   MR_TOTAL_MDI <> MASTER_TOTAL_MDI ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Provisional Reconciliation Required\nThere is Gap in Master Reading and MR Reading ";
			}
		}
		catch(Exception ex){}

		str_query = "SELECT  \n"
			+" 		COUNT(*) \n"
			+" FROM   \n"
			+" 	(SELECT   \n"
			+" 		NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN 1 END),0) MR_TOTAL_KWH,  \n"
			+" 		NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN 1 END),0) MR_TOTAL_KVARH,   \n"
			+" 		NVL(SUM(CASE WHEN UMRMD_METERCATEGORY = 3 THEN 1 END),0) MR_TOTAL_MDI \n"
			+" 	FROM TBL_DOC_INDEX   \n"
			+" 	INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION   \n"
			+" 	INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  \n"
			+" 	WHERE DOC_ID = "+doc_id+" \n"
			+" 		AND UMRMD_METERSTATUS IN (0,1,2,3,4,5,6,7,8) ) \n"
			+" INNER JOIN \n"
			+" 	(SELECT   \n"
			+" 		NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 1 THEN 1    END),0) MASTER_TOTAL_KWH,  \n"
			+" 		NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 2 THEN 1    END),0) MASTER_TOTAL_KVARH,  \n"
			+" 		NVL(SUM(CASE WHEN CMD_METERCATEGORY   = 3 THEN 1    END),0) MASTER_TOTAL_MDI \n"
			+" 	FROM TBL_DOC_INDEX   \n"
			+" 	INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION   \n"
			+" 	INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = UMRD_CUST_ID_REF \n"
			+" 	WHERE DOC_ID = "+doc_id+" \n"
			+" 		AND CMD_METERSTATUS >= 0 ) ON 1=1 \n"
			+" WHERE MR_TOTAL_KWH <> MASTER_TOTAL_KWH  \n"
			+" OR MR_TOTAL_KVARH <> MASTER_TOTAL_KVARH  \n"
			+" OR   MR_TOTAL_MDI <> MASTER_TOTAL_MDI  \n";
		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Provisional Reconciliation Required\nThere is Gap in Master Meters and MR Meters ";
			}
		}
		catch(Exception ex){}

		str_query = "SELECT COUNT(*) FROM \n"
		+" (SELECT  \n"
		+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS IN (-2,-3) THEN 1 END),0) MR_TOTAL_TOBE_DIS, \n"
		+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 1 		 THEN 1 END),0) MR_TOTAL_ACTIVE, \n"
		+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 2		 THEN 1 END),0) MR_TOTAL_DIS, \n"
		+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 3		 THEN 1 END),0) MR_TOTAL_RECONNECTED \n"
		+" FROM TBL_DOC_INDEX  \n"
		+" 		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
		+" 		INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID  \n"
		+" 		WHERE DOCE_CUST_ID_REF = 0 \n"
		+" 		AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+doc_id+") \n"
		+" 		AND DOC_DOCT_ID_REF = (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+")  \n"
		+" 		AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) \n"
		+" ) \n"
		+" INNER JOIN \n"
		+" (SELECT  \n"
		+" NVL(SUM(CASE WHEN CUST_STATUS IN (-2,-3) THEN 1 END),0) MD_TOTAL_TOBE_DIS, \n"
		+" NVL(SUM(CASE WHEN CUST_STATUS = 1 		 THEN 1 END),0) MD_TOTAL_ACTIVE, \n"
		+" NVL(SUM(CASE WHEN CUST_STATUS = 2		 THEN 1 END),0) MD_TOTAL_DIS, \n"
		+" NVL(SUM(CASE WHEN CUST_STATUS = 3		 THEN 1 END),0) MD_TOTAL_RECONNECTED \n"
		+" FROM TBL_MD_CUSTOMERS  \n"
		+" 	WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+doc_id+") \n"
		+" 	AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 4 THEN 1  \n"
		+" 	   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 5 THEN 2  \n"
		+" 	   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 6 THEN 3 END  \n"
		+" 	AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON 1=1 \n"
		+" WHERE MR_TOTAL_TOBE_DIS 	<> MD_TOTAL_TOBE_DIS \n"
		+" OR MR_TOTAL_ACTIVE  	<> MD_TOTAL_ACTIVE \n"
		+" OR MR_TOTAL_DIS     	<> MD_TOTAL_DIS \n"
		+" OR MR_TOTAL_RECONNECTED <> MD_TOTAL_RECONNECTED ";

		str_query = "SELECT COUNT(*) FROM \n"
			+" (SELECT  \n"
			+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS IN (-2,-3) THEN 1 END),0) MR_TOTAL_TOBE_DIS, \n"
			+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 1 		 THEN 1 END),0) MR_TOTAL_ACTIVE, \n"
			+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 2		 THEN 1 END),0) MR_TOTAL_DIS, \n"
			+" NVL(SUM(CASE WHEN UMRD_CUSTOMERSTATUS = 3		 THEN 1 END),0) MR_TOTAL_RECONNECTED \n"
			+" FROM TBL_DOC_INDEX  \n"
			+" 		INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
			+" 		WHERE DOC_ID = "+doc_id+"  \n"
			+" ) \n"
			+" INNER JOIN \n"
			+" (SELECT  \n"
			+" NVL(SUM(CASE WHEN CUST_STATUS IN (-2,-3) THEN 1 END),0) MD_TOTAL_TOBE_DIS, \n"
			+" NVL(SUM(CASE WHEN CUST_STATUS = 1 		 THEN 1 END),0) MD_TOTAL_ACTIVE, \n"
			+" NVL(SUM(CASE WHEN CUST_STATUS = 2		 THEN 1 END),0) MD_TOTAL_DIS, \n"
			+" NVL(SUM(CASE WHEN CUST_STATUS = 3		 THEN 1 END),0) MD_TOTAL_RECONNECTED \n"
			+" FROM TBL_MD_CUSTOMERS  \n"
			+" 	WHERE CUST_B_ID_REF = "+b_id_ref+" AND CUST_OU_ID_REF = "+ou_id_ref+" \n"
			+" 	AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 4 THEN 1  \n"
			+" 	   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 5 THEN 2  \n"
			+" 	   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+doc_id+") = 6 THEN 3 END  \n"
			+" 	AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%') ON 1=1 \n"
			+" WHERE MR_TOTAL_TOBE_DIS 	<> MD_TOTAL_TOBE_DIS \n"
			+" OR MR_TOTAL_ACTIVE  	<> MD_TOTAL_ACTIVE \n"
			+" OR MR_TOTAL_DIS     	<> MD_TOTAL_DIS \n"
			+" OR MR_TOTAL_RECONNECTED <> MD_TOTAL_RECONNECTED ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Provisional Reconciliation Required\nThere is Gap in Master Customer Status and MR Customer Status";
			}
		}
		catch(Exception ex){}

//		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX \n"
//			+" 		INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n"
//			+" 		INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
//			+" 		INNER JOIN TBL_MD_BILLINGCYCLES ON DOC_BILLCYC_ID_REF = BILLCYC_ID \n"
//			+" 		WHERE BILLCYC_ISCURRENT = 1 \n"
//			+" 		AND DOC_DOCT_ID_REF IN (84,21,22,78,35,36,12,10,69,37,34) \n"
//			+" 		AND DOC_DOCS_ID_REF = 10 \n"
//			+" 		AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF, DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = "+doc_id+" AND DOCE_CUST_ID_REF = 0) \n"
//			+" 		AND TO_CHAR(DOCH_TIMESTAMP,'YYYYMMDDHHMISS') > (SELECT TO_CHAR(DOCH_TIMESTAMP,'YYYYMMDDHHMISS') FROM TBL_DOC_INDEX  \n"
//			+" 											INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF WHERE DOC_ID = "+doc_id+") ";

//		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX  \n"
//			+" 		INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID \n"
//			+" 		INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
//			+" 		INNER JOIN TBL_MD_BILLINGCYCLES ON DOC_BILLCYC_ID_REF = BILLCYC_ID  \n"
//			+" 		LEFT OUTER JOIN TBL_CUSTOMERBILLADJUSTMENT ON UCBILLA_DOC_ID_REF = DOC_ID AND UCBILLA_VERSION = DOC_CURRENTVERSION \n"
//			+" 		WHERE BILLCYC_ISCURRENT = 1  \n"
//			+" 		AND (DOC_DOCT_ID_REF IN (21,22,78,35,36,12,10,69,37,34) \n"
//			+" 			OR (DOC_DOCT_ID_REF = 84 AND NVL(UCBILLA_CATAGORY,'') LIKE 'A') ) \n"
//			+" 		AND DOC_DOCS_ID_REF = 10  \n"
//			+" 		AND (DOCE_B_ID_REF,DOCE_OU_ID_REF) = (SELECT DOCE_B_ID_REF, DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = "+doc_id+" AND DOCE_CUST_ID_REF = 0) \n"
//			+" 		AND DOCH_TIMESTAMP > (SELECT DOCH_TIMESTAMP FROM TBL_DOC_INDEX   \n"
//			+" 														INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF AND DOC_CURRENTVERSION = DOCH_VERSION WHERE DOC_ID = "+doc_id+") ";

		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX_DATAENTRY  \n"
			+" 		INNER JOIN TBL_BILLINGDETAIL_DATAENTRY ON UBILLD_DOC_ID_REF = DOC_ID AND UBILLD_VERSION = DOC_CURRENTVERSION \n"
			+"		INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UBILLD_CUST_ID_REF "
			+" 		INNER JOIN TBL_DOC_HISTORY_DATAENTRY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
			+" 		INNER JOIN TBL_CUSTOMERBILLADJ_DATAENTRY ON UCBILLA_DOC_ID_REF = DOC_ID AND UCBILLA_VERSION = DOC_CURRENTVERSION \n"
			+" 		WHERE DOC_BILLCYC_ID_REF = "+billcyc_id_ref+"  \n"
			+" 		AND DOC_DOCT_ID_REF = 84 AND NVL(UCBILLA_CATAGORY,'') LIKE 'A'  \n"
			+" 		AND DOC_DOCS_ID_REF = 10  \n"
			+" 		AND CUST_B_ID_REF = "+b_id_ref+" AND CUST_OU_ID_REF = "+ou_id_ref+" \n"
			+" 		AND DOCH_TIMESTAMP > (SELECT DOCH_TIMESTAMP FROM TBL_DOC_INDEX   \n"
			+" 														INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF AND DOC_CURRENTVERSION = DOCH_VERSION WHERE DOC_ID = "+doc_id+") ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Finalize Failure. Provisional Reconciliation Required";
			}
		}
		catch(Exception ex){ return "RtnError: Finalize Failure. Provisional Reconciliation Required";}

		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX  \n"
			+"		INNER JOIN TBL_CUSTOMER ON UCUST_DOC_ID_REF = DOC_ID AND UCUST_VERSION = DOC_CURRENTVERSION"
			+" 		INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
			+" 		WHERE DOC_BILLCYC_ID_REF = "+billcyc_id_ref+"  \n"
			+" 		AND DOC_DOCT_ID_REF IN (12,10,69)  \n"
			+" 		AND DOC_DOCS_ID_REF = 10  \n"
			+" 		AND UCUST_B_ID_REF = "+b_id_ref+" AND UCUST_OU_ID_REF = "+ou_id_ref+" \n"
			+" 		AND DOCH_TIMESTAMP > (SELECT DOCH_TIMESTAMP FROM TBL_DOC_INDEX   \n"
			+" 														INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF AND DOC_CURRENTVERSION = DOCH_VERSION WHERE DOC_ID = "+doc_id+") ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Finalize Failure. Provisional Reconciliation Required";
			}
		}
		catch(Exception ex){return "RtnError: Finalize Failure. Provisional Reconciliation Required";}

		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX_MU_DATAENTRY  \n"
			+"		INNER JOIN TBL_METERDETAILS_MU_DATAENTRY ON UCMD_DOC_ID_REF = DOC_ID AND UCMD_VERSION = DOC_CURRENTVERSION"
			+"		INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UCMD_CUST_ID_REF "
			+" 		INNER JOIN TBL_DOC_HISTORY_MU_DATAENTRY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
			+" 		WHERE DOC_BILLCYC_ID_REF = "+billcyc_id_ref+"  \n"
			+" 		AND DOC_DOCT_ID_REF IN (35,36)  \n"
			+" 		AND DOC_DOCS_ID_REF = 10  \n"
			+" 		AND CUST_B_ID_REF = "+b_id_ref+" AND CUST_OU_ID_REF = "+ou_id_ref+" \n"
			+" 		AND DOCH_TIMESTAMP > (SELECT DOCH_TIMESTAMP FROM TBL_DOC_INDEX   \n"
			+" 														INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF AND DOC_CURRENTVERSION = DOCH_VERSION WHERE DOC_ID = "+doc_id+") ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Finalize Failure. Provisional Reconciliation Required";
			}
		}
		catch(Exception ex){return "RtnError: Finalize Failure. Provisional Reconciliation Required";}

		str_query = "SELECT COUNT(*) FROM TBL_DOC_INDEX_MU_DATAENTRY  \n"
			+"		INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_DOC_ID_REF = DOC_ID AND UMRD_VERSION = DOC_CURRENTVERSION"
			+"		INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF "
			+" 		INNER JOIN TBL_DOC_HISTORY_MU_DATAENTRY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF \n"
			+" 		WHERE DOC_BILLCYC_ID_REF = "+billcyc_id_ref+"  \n"
			+" 		AND DOC_DOCT_ID_REF = 34  \n"
			+" 		AND DOC_DOCS_ID_REF = 10  \n"
			+" 		AND CUST_B_ID_REF = "+b_id_ref+" AND CUST_OU_ID_REF = "+ou_id_ref+" \n"
			+" 		AND DOCH_TIMESTAMP > (SELECT DOCH_TIMESTAMP FROM TBL_DOC_INDEX   \n"
			+" 														INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOC_DOCS_ID_REF = DOCH_DOCS_ID_REF AND DOC_CURRENTVERSION = DOCH_VERSION WHERE DOC_ID = "+doc_id+") ";

		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				return "RtnError: Finalize Failure. Provisional Reconciliation Required";
			}
		}
		catch(Exception ex){return "RtnError: Finalize Failure. Provisional Reconciliation Required";}

		str_query = "DELETE FROM TBL_BK_CUSTOMERMETERDETAILS \n"
					+" WHERE CMD_CUST_ID_REF IN (SELECT CUST_ID FROM TBL_MD_CUSTOMERS \n"
					+" 							WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +") \n"
					+" 							AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1  \n"
					+" 							   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2  \n"
					+" 														   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END  \n"
					+" 						) \n";
		cmdoc_doc.prt_vid_setQuery(str_query);
		if(!cmdoc_doc.pbl_bln_executeQuery())
			return "RtnError: "+"Error in Finalizing Document (Backup Error 1)";

		str_query = "INSERT INTO TBL_BK_CUSTOMERMETERDETAILS \n"
					+" SELECT TBL_MD_CUSTOMERMETERDETAILS.* FROM TBL_MD_CUSTOMERMETERDETAILS \n"
					+" INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = CMD_CUST_ID_REF \n"
					+" WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_CUST_ID_REF = 0 AND DOCE_DOC_ID_REF = "+ doc_id +") \n"
					+" 							AND CUST_CONNECTIONTYPE = CASE WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 4 THEN 1  \n"
					+" 							   							   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 5 THEN 2  \n"
					+" 														   WHEN (SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ doc_id +") = 6 THEN 3 END  \n";

		cmdoc_doc.prt_vid_setQuery(str_query);
		if(!cmdoc_doc.pbl_bln_executeQuery())
			return "RtnError: "+"Error in Finalizing Document (Backup Error 2)";

		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Error in finalizing document";
		}

		if (cmdoc_doc != null)
		{
			if (pbl_bln_finalizeMRPreEnter(cmdoc_doc))
            {
				cmdoc_doc.prt_vid_setQuery("UPDATE MR_CP_TAB2 SET ISSELECTED='N', MR_DOCS_ID_REF = 6, STATUS = 'Finalized', ACTUAL_DATE = sysdate WHERE ISSELECTED='Y' AND MR_CP_TAB1_ID = "+ m_int_recID);
                cmdoc_doc.pbl_bln_executeQuery();
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				m_pi_ProcessInfo.refreshWindow(1);
				
				cmdoc_doc.prt_vid_setQuery("INSERT INTO TBL_RP_CP90(RCP90_BILLCYC_ID_REF,RCP90_CUST_ID_REF,RCP90_UMRMD_ID_REF,RCP90_CMD_METER_ID_REF,RCP90_AGE,RCP90_TYPE) "
											+" SELECT DOC_BILLCYC_ID_REF,UMRD_CUST_ID_REF,UMRMD_ID,UMRMD_CMD_METER_ID_REF,UMRMD_DEFECTIVEAGE, "
											+" CASE WHEN DOC_DOCT_ID_REF <> 4 THEN 1 "
											+" WHEN DOC_DOCT_ID_REF = 4 AND UMRMD_METERSTATUS = 6 THEN 1  "
											+" WHEN DOC_DOCT_ID_REF = 4 AND UMRMD_METERSTATUS = 4 THEN 2 END TYPE"
											+" FROM TBL_DOC_INDEX "
											+" INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND UMRD_VERSION = DOC_CURRENTVERSION "
											+" INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID "
											+" WHERE DOC_ID = "+doc_id+" "
											+" AND DOC_DOCT_ID_REF IN (4,5,6) "
											+" AND DOC_DOCS_ID_REF = 6 "
											+" AND UMRMD_METERCATEGORY = 1 "
											+" AND UMRMD_SETNO = 1 "
											+" AND UMRMD_METERSTATUS IN (CASE WHEN DOC_DOCT_ID_REF = 4 THEN 6 ELSE 4 END,CASE WHEN DOC_DOCT_ID_REF = 4 THEN 4 END)");
				cmdoc_doc.pbl_bln_executeQuery();	

				// from Compiere.jar (03 Aug 2026), not in the team lead source: CNIC data + customer latitude / longitude
				str_query = "SELECT OU_CODE FROM TBL_MD_OPERATIONUNITS WHERE OU_ID  = " + ou_id_ref;
				int ou_code = 0, connectiontype = 0;
				cmdoc_doc.prt_vid_setQuery(str_query);
				try
				{
					ou_code = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
				}
				catch(Exception ex){}
				str_query = "SELECT CASE WHEN DOC_DOCT_ID_REF = 4 THEN 1 WHEN DOC_DOCT_ID_REF = 5 THEN 2 ELSE 3 END FROM TBL_DOC_INDEX WHERE DOC_ID = " + doc_id;
				cmdoc_doc.prt_vid_setQuery(str_query);
				try
				{
					connectiontype = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
				}
				catch(Exception ex){}
				cmdoc_doc = new pbl_cls_CMDocument();
				System.out.println("{ ? = call FNC_MR_CNIC_DATA(" + b_id_ref + "," + ou_code + "," + connectiontype + ") }");
				// the function returns a row count, so "failure" is printed unless it is 1; Compiere goes on either way
				if (!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_MR_CNIC_DATA(" + b_id_ref + "," + ou_code + "," + connectiontype + ") }"))
					System.out.println("FNC_MR_CNIC_DATA failure");
				str_query = "UPDATE TBL_MD_CUSTOMERS  SET (CUST_LATITUDE,CUST_LONGITUDE)=(SELECT UMRLL_LATITUDE,UMRLL_LONGITUDE FROM TBL_MRLATITUDE_LONGITUDE  WHERE UMRLL_BILLCYC_ID_REF = "
						+ billcyc_id_ref + " AND UMRLL_DOC_ID_REF = " + doc_id + " AND UMRLL_CUST_ID_REF=CUST_ID) "
						+ " WHERE CUST_ID IN (SELECT UMRLL_CUST_ID_REF  FROM TBL_MRLATITUDE_LONGITUDE  WHERE UMRLL_BILLCYC_ID_REF = " + billcyc_id_ref
						+ " AND UMRLL_DOC_ID_REF = " + doc_id + " AND (UMRLL_LATITUDE <> 0 OR UMRLL_LONGITUDE <> 0)) ";
				cmdoc_doc.prt_vid_setQuery(str_query);
				cmdoc_doc.pbl_bln_executeQuery();
                return "Document Finalized:";
            }
            else
            {
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
    			return "RtnError: "+"Error in finalizing document";

            }

		}
		else
        {
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
            return "RtnError: "+"Document not created";
        }

	}
	else if(int_pid == 1000128)//allow edit
	{
		int int_count = 0 ;
		System.out.println("In allow edit process name");
		//String str_query = "SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID = "+m_int_UserID;
		str_query = "SELECT DOC_DOCT_ID_REF,TBL_DOC_INDEX.DOC_ID FROM MR_CP_TAB2 \n"
							+" INNER JOIN TBL_DOC_INDEX ON TBL_DOC_INDEX.DOC_ID = MR_CP_TAB2.DOC_ID \n"
							+" WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID = "+m_int_recID;
		cmdoc_doc=new pbl_cls_CMDocument();
		cmdoc_doc.prt_vid_setQuery(str_query);
		int doct_id=0,doc_id=0;
		try
		{
			doct_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex){}
		try
		{
			doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
		}
		catch(Exception ex){}

		if(doct_id == 135)
		{
			System.out.println("{ ? = call FNC_ALLOWEDIT_LOADFACTOR("+doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }");
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_ALLOWEDIT_LOADFACTOR("+doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }"))
			{
				return "RtnError: "+"Document Allow Edit Failure";
			}
			return "Document Allow Edit Successfully";
		}
	if ( m_int_UserID != 0 ){
		if (doct_id == 4)
		{
//			if (!((    m_int_UserID == 0       || m_int_UserID == 1001522 || m_int_UserID == 1006439 || m_int_UserID == 1001913 || m_int_UserID == 1001914
//					|| m_int_UserID == 1000515 || m_int_UserID == 1003351 || m_int_UserID == 1000513
//					//|| m_int_UserID == 1000749 
//					|| m_int_UserID == 1002585
//					|| m_int_UserID == 1012891
//					|| m_int_UserID == 1000648 || m_int_UserID == 1000879
//					|| m_int_UserID == 1000884 || m_int_UserID == 1000646 || m_int_UserID == 1000740
//					|| m_int_UserID == 1000678 || m_int_UserID == 1000667 || m_int_UserID == 1002550
//					|| m_int_UserID == 1002551 || m_int_UserID == 1000666 || m_int_UserID == 1002548
//					|| m_int_UserID == 1002551 || m_int_UserID == 1002553 || m_int_UserID == 1002582
//					|| m_int_UserID == 1001524 || m_int_UserID == 1001523 || m_int_UserID == 1000778
//					|| m_int_UserID == 1007715
//					|| m_int_UserID == 1008054 || m_int_UserID == 1007896 || m_int_UserID == 1007895 || m_int_UserID == 1009150
//					|| m_int_UserID == 1000740 || m_int_UserID == 1004377
//					|| m_int_UserID == 1015544 || m_int_UserID == 1004377
//				    || m_int_UserID == 1013074
//					|| m_int_UserID == 1017477)))
			
			
			cmdoc_doc.prt_vid_setQuery(" SELECT COUNT(*)  " +
					"  FROM TBL_ALLOW_MR_TRANS WHERE MRA_ALLOWEDIT_GEN = 1 " +
					"AND MRA_USR_ID = "+m_int_UserID+"  ") ;
            int_count =  Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			
			if (int_count == 0)
		       return "RtnError: You are not Allowed to Edit MR.";
		 	
		}
		else
		{
//			if (!((m_int_UserID == 0
//					 || m_int_UserID == 1001522
//					 || m_int_UserID == 1006439
//					 || m_int_UserID == 1000890
//					 || m_int_UserID == 1001522
//					 || m_int_UserID == 1000659
//					 || m_int_UserID == 1000666
//					 || m_int_UserID == 1002540
//					 || m_int_UserID == 1002550
//					 || m_int_UserID == 1002553
//					 || m_int_UserID == 1002548 || m_int_UserID == 1002551 || m_int_UserID == 1002553 || m_int_UserID == 1002582
//					 || m_int_UserID == 1000862 || m_int_UserID == 1001656 || m_int_UserID == 1000863 || m_int_UserID == 1002741 || m_int_UserID == 1001655 || m_int_UserID == 1009150
//					 || m_int_UserID == 1002585
//					 || m_int_UserID == 1000740
//					)))
			cmdoc_doc.prt_vid_setQuery(" SELECT COUNT(*)  " +
					"  FROM TBL_ALLOW_MR_TRANS WHERE MRA_ALLOWEDIT_MDI = 1 " +
					"AND MRA_USR_ID = "+m_int_UserID+" ") ;
            int_count =  Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));			
			if (int_count == 0)
				return "RtnError: You are not Allowed to Edit MR";								
		}
	}
		//String str_Name = cmdoc_doc.pbl_bln_executeQuery(1);
//		String names[]=new String[1];	02-10-2009
//		names[0]="mr_cp_tab2";			02-10-2009



		if (!cmdoc_doc.pbl_bln_addNewTable("MR_CP_TAB2","SELECT * FROM MR_CP_TAB2 WHERE ISSELECTED = 'Y' AND MR_CP_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_CP_TAB2");
			cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
			return "RtnError: "+"Editing allowed failure";
		}
		if (cmdoc_doc != null)
		{
			if (!pbl_bln_allowMREditing(cmdoc_doc))
			{
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				return "RtnError: "+"Failure (Allow Edit)";
			}
			else
			{
				cmdoc_doc.prt_vid_setQuery("UPDATE MR_CP_TAB2 SET ISSELECTED='N', MR_DOCS_ID_REF = 7, STATUS = 'Editing Allowed' WHERE ISSELECTED='Y' AND MR_CP_TAB1_ID = "+ m_int_recID);
                cmdoc_doc.pbl_bln_executeQuery();
				cmdoc_doc.pbl_vid_removeTable("MR_CP_TAB2");
				m_pi_ProcessInfo.refreshWindow(1);

				if (doct_id == 4 || doct_id == 5 ||doct_id == 6)
				{
					str_query = "DELETE FROM TBL_BILLING_STATUS "
								+"WHERE (BILLCYC_ID_REF,B_ID_REF,OU_ID_REF,CONNECTIONTYPE) = (SELECT DOC_BILLCYC_ID_REF, DOCE_B_ID_REF, DOCE_OU_ID_REF,CASE WHEN DOC_DOCT_ID_REF = 4 THEN 1 WHEN DOC_DOCT_ID_REF = 5 THEN 2 WHEN DOC_DOCT_ID_REF = 6 THEN 3 END "
								+" FROM TBL_DOC_INDEX "
								+" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 "
								+" WHERE DOC_ID = "+doc_id+")";

					cmdoc_doc.prt_vid_setQuery(str_query);
					cmdoc_doc.pbl_bln_executeQuery();
				}
				return "Successfully (Allow Edit)";
			}

		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000129)//proceed
	{
		System.out.println("In proceed process name");

		int int_docID=-1;
		int int_docStatus=-1;
		str_query="";
		int_docID = prv_int_getDocumentID("mr_pe_tab1","mr_pe_id", m_int_recID);

		if (int_docID==-1)
		{
			System.out.println("Invalid Document ID in doIt() else if proceed");
			return "Data not saved as soft copy";
		}//end of if
		cmdoc_doc= new pbl_cls_CMDocument();
		if (cmdoc_doc == null)
        {
            return "RtnError: "+"Document not created";
        }
		try
		{
			cmdoc_doc.prt_vid_setQuery("select DOC_DOCS_ID_REF from tbl_doc_index where DOC_ID = "+int_docID);

			System.out.println("query = "+ "select DOC_DOCS_ID_REF from tbl_doc_index where DOC_ID = "+int_docID);
			System.out.println("status = "+ cmdoc_doc.pbl_bln_executeQuery(1));

			int_docStatus = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			System.out.println("int_docStatus = "+ int_docStatus);
		}
		catch(Exception e)
		{
			int_docStatus=-1;
			return "RtnError: "+"Invalid doc status of id="+int_docID;
		}
		if (int_docStatus!=1)
		{
			System.out.println("Pre-enter cannot be exported");
			return "RtnError: "+"Pre-enter cannot be exported";

		}
		//cmdoc_doc.prt_vid_setQuery("select GENERATE_SOFT_COPY from mr_pe_tab3 where MR_PE_TAB3_ID = (select MR_PE_TAB3_ID from mr_pe_tab3 where mr_pe_id ="+m_int_recID+") ");

		cmdoc_doc.prt_vid_setQuery("select GENERATE_SOFT_COPY, PRINT_PRE_ENTER from mr_pe_tab3 where MR_PE_ID  ="+m_int_recID+" ");
		System.out.println("query = select GENERATE_SOFT_COPY, PRINT_PRE_ENTER from mr_pe_tab3 where MR_PE_ID  ="+m_int_recID+" ");
		if ((cmdoc_doc.pbl_bln_executeQuery(1)).charAt(0)=='Y')
		{
			if (! pbl_bln_generateMRPreEnter1(int_docID, m_int_recID, cmdoc_doc))
			{
				System.out.println("data not saved error in pbl_bln_generateMRPreEnter1(m_int_recID)  (in doIt()) else if proceed");
				//ADialog.error(1,null,"Pre-enter generation failure.");
				return "RtnError: "+"Data not saved as soft copy";
			}

			str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
			str_query += int_docID+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",0,'Exported Softcopy',4,4)";

			cmdoc_doc.prt_vid_setQuery(str_query);

			if (! prv_bln_addTransaction(cmdoc_doc, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
//				obj_GenerateSoftCopy.pbl_bln_Rollback();
				return "";
			}

			str_query = "update tbl_doc_index set DOC_DOCS_ID_REF = 4 where DOC_ID = "+ int_docID;

			if (! prv_bln_addTransaction(cmdoc_doc, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
//				obj_GenerateSoftCopy.pbl_bln_Rollback();
				//ADialog.error(1,null,"Pre-enter generation failure.");
				return "RtnError: "+"Pre-enter generation failure.";
			}


			if (!cmdoc_doc.pbl_bln_CommitTransaction())
			{
				System.out.println("******** Error in commiting oracle connection ");
				//ADialog.error(1,null,"Pre-enter generation failure.");
				return "RtnError: "+"Pre-enter generation failure.";
			}
			System.out.println("pbl_cls_GenerateSoftCopy = is called **********");

			pbl_cls_GenerateSoftCopy obj_GenerateSoftCopy = new pbl_cls_GenerateSoftCopy(int_docID);

			if (!(obj_GenerateSoftCopy.pbl_bln_SaveData()))
			{
				System.out.println("data not saved error in pbl_cls_GenerateSoftCopyin class (in doIt()) else if proceed");
				//ADialog.error(1,null,"Pre-enter generation failure.");
				return "RtnError: "+"Data not saved as soft copy";
			}//end of if
			else
			{

				if (!obj_GenerateSoftCopy.pbl_bln_Commit())
				{
					System.out.println("******** Error in commiting access file connection ");
					//ADialog.error(1,null,"Pre-enter generation failure.");
					return "RtnError: "+"Pre-enter generation failure.";
				}

				m_pi_ProcessInfo.refreshWindow(0);
				m_pi_ProcessInfo.refreshWindow(1);
				m_pi_ProcessInfo.refreshWindow(2);
				//ADialog.info(1,null,"Pre-enter generated successfully.");
				return "Data saved as soft copy at\t:: " + obj_GenerateSoftCopy.str_filePath;
			}

		}
		else
		{
			if ((cmdoc_doc.pbl_bln_executeQuery(2)).charAt(0)=='Y')
			{
				if (! pbl_bln_generateMRPreEnter1(int_docID, m_int_recID, cmdoc_doc))
				{
					System.out.println("data not saved error in pbl_bln_generateMRPreEnter1(m_int_recID)  (in doIt()) else if proceed");
					//ADialog.error(1,null,"Pre-enter generation failure.");
					return "RtnError: "+"Data not saved as soft copy";


				}
				else
				{
					if (!cmdoc_doc.pbl_bln_CommitTransaction())
					{
						System.out.println("******** Error in commiting oracle connection ");
						//ADialog.error(1,null,"Pre-enter generation failure.");
						return "RtnError: "+"Pre-enter generation failure.";
					}
					m_pi_ProcessInfo.refreshWindow(0);
					m_pi_ProcessInfo.refreshWindow(1);
					m_pi_ProcessInfo.refreshWindow(2);

					//ADialog.info(1,null,"Pre-enter generated successfully.");
					return "Functionality for Printing not Defined but preenter generated";
				}
			}


			//ADialog.error(1,null,"Please select anyone option to Proceed.");
			return "Nothing to do. Please select option(s).";
		}




	}
	else if(int_pid == 1000130)//submit
	{
		System.out.println("In submit process name");

//		String names[]=new String[3];    02-10-2009
//		names[0]="mr_k_tab2";			 02-10-2009
//		names[1]="mr_k_tab1";			 02-10-2009
//		names[2]="mr_mdi_k_tab4";		 02-10-2009

		//16062009
		//Query to update overlook ='N'
		//*****************************

		int int_doc_id, int_doc_type=0,int_doc_version=0;
		String strQuery = "";

		cmdoc_doc= new pbl_cls_CMDocument();

		str_query = "SELECT ACR_DOC_ID_REF FROM MR_LF_TAB0 WHERE MR_LF_TAB0_ID = " + m_int_recID;
		cmdoc_doc.prt_vid_setQuery(str_query);
		try
		{
			int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
		}
		catch(Exception ex)
		{int_doc_id = 0;}

		if (int_doc_id == 0)
			int_doc_id= prv_int_getDocumentID("mr_k_tab1");
		if (int_doc_id==-1)
		{
			System.out.println("Invalid document id in submit.");
		//	return false;
		}


		strQuery = "select doc_doct_id_ref,DOC_CURRENTVERSION from tbl_doc_index where doc_id = "+ int_doc_id;
		cmdoc_doc.prt_vid_setQuery(strQuery);
		try
		{
			int_doc_type    = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			int_doc_version = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(2));
		}
		catch(Exception e)
		{
			System.out.println("***** Invalid Document Type ");
		//	return false;
		}


		if(int_doc_type == 135 )
		{
			System.out.println("{ ? = call FNC_SAVE_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }");
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_SAVE_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }"))
			{
				return "RtnError: "+"Document not saved";
			}

			System.out.println("{ ? = call FNC_SUBMIT_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }");
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_SUBMIT_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }"))
			{
				return "RtnError: "+"Document Submition Faulure";
			}
			m_pi_ProcessInfo.setCloseWindow();
			return "Document Submitted Successfully";
		}

		strQuery = " SELECT COUNT(*) FROM ( \n"
			+" SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) "+ (int_doc_type == 4 ? "  " : ",METER_CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")+" \n"
			+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 \n"
			+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")+" \n"
			+" HAVING COUNT(*)>1 ) ";
		cmdoc_doc.prt_vid_setQuery(strQuery);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
			{
				/*strQuery = " SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) COUNTER "+ (int_doc_type == 4 ? " ,'KWH' CAT " : ",DECODE(METER_CAT,0,'MDI',1,'KWH',2,'KVARH') CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")
					+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 "
					+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")
					+" HAVING COUNT(*)>1  "
					+" ORDER BY CUSTOMER_ID,METER_SEQ ,CAT" ;
				cmdoc_doc.pbl_bln_addNewTable("DUPLICATE", strQuery);
				strQuery = "";
				while (cmdoc_doc.pbl_bln_isNextRowAvailable("DUPLICATE"))
				{
					strQuery = strQuery+ "CUST_ID = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CUSTOMER_ID")
					+" , SET NO. = "+cmdoc_doc.pbl_str_getData("DUPLICATE","METER_SEQ")
					+" , CAT = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CAT")
					+" , DUPLICATE METERS = "+cmdoc_doc.pbl_str_getData("DUPLICATE","COUNTER")+"\n";
				}
				return "RtnError: Submission Failure. Reason as bellow:\n"+strQuery; */
				return "RtnError: Submission Failure. Unexpected Error 99801";
			}
		}
		catch(Exception ex)
		{}
		if(int_doc_version <= 1)
		{
			System.out.println("**** Error in Submitted MR Document before Provisional Reconcile");
			return "RtnError: "+"Document cannot be Submitted! Run Provisional Reconcile First.";
		}

		strQuery = " SELECT \n"
			+" 		COUNT(*)  \n"
			+" FROM \n"
			+" 		(SELECT DOC_BILLCYC_ID_REF, BILLCYC_ID \n"
			+" 		FROM TBL_DOC_INDEX \n"
			+" 		INNER JOIN TBL_MD_BILLINGCYCLES ON 1=1 \n"
			+" 		WHERE DOC_ID = "+ int_doc_id +" \n"
			+" 		AND BILLCYC_ISCURRENT = 1) \n"
			+" WHERE DOC_BILLCYC_ID_REF = BILLCYC_ID";
		cmdoc_doc.prt_vid_setQuery(strQuery);
		try
		{
			if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) != 1)
			{
				return "RtnError: "+"Document cannot be Submitted! Wait for MonthEnd.";
			}
		}catch(Exception ex){}
		if (int_doc_type == 4 )
		{
			strQuery=" update mr_k_tab2 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;

		}
		else
		{
			strQuery="update mr_mdi_k_tab4 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;
		}

		cmdoc_doc.prt_vid_setQuery(strQuery);
		cmdoc_doc.pbl_bln_executeQuery();

		//*****************************



		if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB1");
			return "RtnError: "+"Document not submitted";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB2");
			return "RtnError: "+"Document not submitted";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_MDI_K_TAB4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_MDI_K_TAB4");
			return "RtnError: "+"Document not submitted";
		}
		if (cmdoc_doc != null)
		{
			str_query = pbl_str_submitMRPreEnter(cmdoc_doc, new pbl_cls_CMDocument());
			if (str_query.equals("MR Submitted Successfully"))
			{
//				m_pi_ProcessInfo.refreshWindow(0);
//		        m_pi_ProcessInfo.refreshWindow(1);
//				m_pi_ProcessInfo.refreshWindow(2);

				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");

				if(int_doc_type != 135 )
				{
					System.out.println("{ ? = call FNC_CREATE_LOADFACTOR_DOC("+int_doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }");
					if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_CREATE_LOADFACTOR_DOC("+int_doc_id+","+m_int_UserID+","+ m_int_OU_ID+") }"))
					{
						return "RtnError: "+"Document Submition Faulure";
					}
					//m_pi_ProcessInfo.setCloseWindow();
					//return "Document Submitted Successfully";
				}
				m_pi_ProcessInfo.setCloseWindow();
				if (int_doc_type == 4 || int_doc_type == 5 ||int_doc_type == 6)
				{
					str_query = "INSERT INTO TBL_BILLING_STATUS SELECT DOC_BILLCYC_ID_REF, DOCE_B_ID_REF, DOCE_OU_ID_REF, CASE WHEN DOC_DOCT_ID_REF = 4 THEN 1 WHEN DOC_DOCT_ID_REF = 5 THEN 2 WHEN DOC_DOCT_ID_REF = 6 THEN 3 END  "
									+" FROM TBL_DOC_INDEX "
									+" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 "
									+" WHERE DOC_ID = "+int_doc_id;
					cmdoc_doc.prt_vid_setQuery(str_query);
					cmdoc_doc.pbl_bln_executeQuery();
				}
				return "Document submitted successfully";
			}
			else
			{
						cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
						cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
						cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");
						return "RtnError: "+str_query;
			}

		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000131)//save
	{
		System.out.println("In save process name");
//		String names[]=new String[3];	02-10-2009
//
//		names[0]="mr_k_tab1";			02-10-2009
//		names[1]="mr_k_tab2";
//		names[2]="mr_mdi_k_tab4";

		//16062009
		// Query to update overlook = 'N'
		//*************************************

			int int_doc_id, int_doc_type=0;
			String strQuery = "";

			cmdoc_doc= new pbl_cls_CMDocument();

			str_query = "SELECT ACR_DOC_ID_REF FROM MR_LF_TAB0 WHERE MR_LF_TAB0_ID = " + m_int_recID;
			cmdoc_doc.prt_vid_setQuery(str_query);
			try
			{
				int_doc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			}
			catch(Exception ex)
			{int_doc_id = 0;}

			if (int_doc_id == 0)
				int_doc_id= prv_int_getDocumentID("mr_k_tab1");
			if (int_doc_id==-1)
			{
				System.out.println("Invalid document id in Save.");
//				return false;
			}
			strQuery = "select doc_doct_id_ref from tbl_doc_index where doc_id = "+ int_doc_id;
			cmdoc_doc.prt_vid_setQuery(strQuery);
			try
			{
				int_doc_type = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("***** Invalid Document Type ");
			}
//			strQuery = " SELECT COUNT(*) FROM ( "
//				+" SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) "+ (int_doc_type == 4 ? "  " : ",METER_CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")
//				+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 "
//				+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")
//				+" HAVING COUNT(*)>1 ) ";
//			cmdoc_doc.prt_vid_setQuery(strQuery);
//			try
//			{
//				if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
//				{
//					strQuery = " SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) COUNTER "+ (int_doc_type == 4 ? " ,'KWH' CAT " : ",DECODE(METER_CAT,0,'MDI',1,'KWH',2,'KVARH') CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")
//						+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 "
//						+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")
//						+" HAVING COUNT(*)>1  "
//						+" ORDER BY CUSTOMER_ID,METER_SEQ ,CAT" ;
//					cmdoc_doc.pbl_bln_addNewTable("DUPLICATE", strQuery);
//					strQuery = "";
//					while (cmdoc_doc.pbl_bln_isNextRowAvailable("DUPLICATE"))
//					{
//						strQuery = strQuery+ "CUST_ID = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CUSTOMER_ID")
//						+" , SET NO. = "+cmdoc_doc.pbl_str_getData("DUPLICATE","METER_SEQ")
//						+" , CAT = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CAT")
//						+" , DUPLICATE METERS = "+cmdoc_doc.pbl_str_getData("DUPLICATE","COUNTER")+"\n";
//					}
//					return "RtnError: Save Failure. Duplicate Sets:\n"+strQuery;
//				}
//			}
//			catch(Exception ex)
//			{}


			if(int_doc_type == 135)
			{
				System.out.println("{ ? = call FNC_SAVE_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }");
				if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_SAVE_LOADFACTOR("+m_int_recID+","+m_int_UserID+","+ m_int_OU_ID+") }"))
				{
					return "RtnError: "+"Document not saved";
				}
				return "Document Saved Successfully";
			}

			if (int_doc_type == 4 )
			{
				strQuery=" update mr_k_tab2 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;

			}
			else
			{
				strQuery="update mr_mdi_k_tab4 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;
			}

			cmdoc_doc.prt_vid_setQuery(strQuery);
			cmdoc_doc.pbl_bln_executeQuery();


		//*************************************

        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB1");
			//ADialog.error(1,null,"Document saving failure.");
			return "RtnError: "+"Document not saved";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB2");
			//ADialog.error(1,null,"Document saving failure.");
			return "RtnError: "+"Document not saved";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_MDI_K_TAB4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_MDI_K_TAB4");
			//ADialog.error(1,null,"Document saving failure.");
			return "RtnError: "+"Document not saved";
		}
		if (cmdoc_doc != null)
		{
			if (pbl_bln_saveMRPreEnter(cmdoc_doc,cmdoc_doc))
			{
				//ADialog.info(1,null,"Document saved.");

				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");

				return "Document Saved Successfully";
			}

			else
			{
				//ADialog.error(1,null,"Document saving failure.");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");

				return "RtnError: "+"Document not saved";
			}
		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000132)//print
	{
		System.out.println("In print process name");

		String names[]=new String[1];
		names[0]="mr_cp_tab2";

		cmdoc_doc=pbl_cls_CMDocument.pbl_stc_cmdoc_prepare(names);
		if (cmdoc_doc != null)
		{
			return "!!!____ functionality not defined in process ____!!!";
		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000133)//finalize mr2
	{
		System.out.println("In finalize mr2 process name");

		cmdoc_doc= new pbl_cls_CMDocument();

		if (cmdoc_doc != null)
		{
			if (!cmdoc_doc.pbl_bln_addNewTable("mr_vd_tab1","SELECT * FROM mr_vd_tab1 WHERE mr_vd_tab1_ID =  "+m_int_recID+""))
			{
				System.out.println("**** Error in adding new table mr_vd_tab1");
				cmdoc_doc.pbl_vid_removeTable("mr_vd_tab1");
				return "RtnError: "+"Document not saved";
			}
			if (pbl_bln_finalizeMRPreEnter2(cmdoc_doc))
            {

				cmdoc_doc.prt_vid_setQuery("delete from mr_vd_tab1 where MR_VD_TAB1_ID = " + m_int_recID );
				cmdoc_doc.pbl_bln_executeQuery();

				cmdoc_doc.prt_vid_setQuery("delete from mr_vd_tab2 where MR_VD_TAB1_ID = " + m_int_recID);
				cmdoc_doc.pbl_bln_executeQuery();

				cmdoc_doc.prt_vid_setQuery("delete from mr_vd_tab3 where MR_VD_TAB1_ID = " + m_int_recID);
				cmdoc_doc.pbl_bln_executeQuery();

				 cmdoc_doc.prt_vid_setQuery("delete from mr_mdi_vd_tab4 where MR_VD_TAB1_ID = " + m_int_recID);
				cmdoc_doc.pbl_bln_executeQuery();

				cmdoc_doc.pbl_vid_removeTable("mr_vd_tab1");
				m_pi_ProcessInfo.setCloseWindow();

				return "Document finalized Successfully";
            }
			else
            {
				cmdoc_doc.pbl_vid_removeTable("mr_vd_tab1");
				return "RtnError: "+"Document not finalized Successfully";
            }


			//return "!!!____ functionality not defined in process : "+processName+" ____!!!";
		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000134)// allow edit2
	{
		System.out.println("In allow edit2 process name");

		String names[]=new String[1];
		names[0]="mr_vd_tab2";

		cmdoc_doc=pbl_cls_CMDocument.pbl_stc_cmdoc_prepare(names);

        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB1");
			return "RtnError: "+"Document not editing allowed";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB2");
			return "RtnError: "+"Document not editing allowed";
		}
        if (!cmdoc_doc.pbl_bln_addNewTable("MR_MDI_K_TAB4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_MDI_K_TAB4");
			return "RtnError: "+"Document not editing allowed";
		}

        if (cmdoc_doc != null)
		{
			if (pbl_bln_allowMREditing2(cmdoc_doc))
            {
				m_pi_ProcessInfo.setCloseWindow();

				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");


                return "Editing allowed";
            }
			else
            {
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");

				return "RtnError: "+"Editing not allowed";
            }

		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000135)//print2
	{
		System.out.println("In print2 process name");
		String names[]=new String[1];
		names[0]="mr_cp_tab2";
		cmdoc_doc=pbl_cls_CMDocument.pbl_stc_cmdoc_prepare(names);
		if (cmdoc_doc != null)
		{
			return "!!!____ functionality not defined in process ____!!!";
		}
		else
			return "Document not created";

	}
	else if(int_pid == 1000179)//Reconcile
	{
		System.out.println("In  process Reconcile");

//		String names[]=new String[3];	 02-10-2009
//		names[0]="mr_k_tab1";			 02-10-2009
//		names[1]="mr_k_tab2";
//		names[2]="mr_mdi_k_tab4";

		//16062009
		//Query to update overlook ='N'
		//**************************************

			int int_doc_id, int_doc_type=0,int_billcyc_id_ref = 0;
			String strQuery = "";

			cmdoc_doc= new pbl_cls_CMDocument();

			int_doc_id= prv_int_getDocumentID("mr_k_tab1");
			if (int_doc_id==-1)
			{
				System.out.println("Invalid document id in Reconcile");
//				return false;
			}
			strQuery = "select doc_billcyc_id_ref from tbl_doc_index where doc_id = "+ int_doc_id;
			cmdoc_doc.prt_vid_setQuery(strQuery);
			try
			{
				int_billcyc_id_ref = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("***** Invalid Document Type ");
	//			return false;
			}
			strQuery = "select doc_doct_id_ref from tbl_doc_index where doc_id = "+ int_doc_id;
			cmdoc_doc.prt_vid_setQuery(strQuery);
			try
			{
				int_doc_type = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("***** Invalid Document Type ");
	//			return false;
			}

			/*strQuery = " SELECT COUNT(*) FROM ( "
				+" SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) "+ (int_doc_type == 4 ? "  " : ",METER_CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")
				+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 "
				+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")
				+" HAVING COUNT(*)>1 ) ";
			cmdoc_doc.prt_vid_setQuery(strQuery);
			try
			{
				if(Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1)) > 0)
				{
					strQuery = " SELECT CUSTOMER_ID,METER_SEQ,COUNT(*) COUNTER "+ (int_doc_type == 4 ? " ,'KWH' CAT " : ",DECODE(METER_CAT,0,'MDI',1,'KWH',2,'KVARH') CAT ") +" FROM "+ (int_doc_type == 4 ? " MR_K_TAB2 " : " MR_MDI_K_TAB4 ")
						+" WHERE MR_K_TAB1_ID = "+ m_int_recID +" AND NVL(METER_STATUS,0) <> 9 "
						+" GROUP BY CUSTOMER_ID,METER_SEQ "+(int_doc_type == 4 ? "  " : ",METER_CAT ")
						+" HAVING COUNT(*)>1  "
						+" ORDER BY CUSTOMER_ID,METER_SEQ ,CAT" ;
					cmdoc_doc.pbl_bln_addNewTable("DUPLICATE", strQuery);
					strQuery = "";
					while (cmdoc_doc.pbl_bln_isNextRowAvailable("DUPLICATE"))
					{
						strQuery = strQuery+ "CUST_ID = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CUSTOMER_ID")
						+" , SET NO. = "+cmdoc_doc.pbl_str_getData("DUPLICATE","METER_SEQ")
						+" , CAT = "+cmdoc_doc.pbl_str_getData("DUPLICATE","CAT")
						+" , DUPLICATE METERS = "+cmdoc_doc.pbl_str_getData("DUPLICATE","COUNTER")+"\n";
					}
					return "RtnError: Reconcile Failure. Duplicate Sets:\n"+strQuery;
					//return "RtnError: Reconcile Failure. Unexpected Error 99801.";

				}
			}
			catch(Exception ex)
			{}*/


			//reconciel from db
			if (true)
			{
				//for (int i=0; i<50; i++)
				//{

				if (int_doc_type == 4)
				{

					System.out.println("{ ? = call FNC_RECONCILE_MR ("+m_int_recID+","+int_doc_id+","+int_doc_type+") }");
					String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR("+m_int_recID+","+int_doc_id+","+int_doc_type+") }");
					if(!str_return.equals("1"))
					{
						System.out.println("MR not Reconcile");
						return "RtnError: Reconcilation Failure\n"+str_return;
					}
				}
				else
				{
					System.out.println("{ ? = call FNC_RECONCILE_MR_MDI ("+m_int_recID+","+int_doc_id+","+int_doc_type+") }");
					if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI("+m_int_recID+","+int_doc_id+","+int_doc_type+") }"))
					{
						System.out.println("MR not Reconcile");
						return "RtnError: Reconcilation Failure";
					}
				}
				//}
				m_pi_ProcessInfo.refreshWindow(0);
		        m_pi_ProcessInfo.refreshWindow(1);
				m_pi_ProcessInfo.refreshWindow(2);
				return "Reconciled Successfully";

			}
			if (int_doc_type == 4 )
			{
				strQuery="update mr_k_tab2 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;
			}
			else
			{
				strQuery="update mr_mdi_k_tab4 set ISOVERLOOKED = 'N' where  EXCEPTIONS is null and MR_K_TAB1_ID = "+m_int_recID;
			}

			cmdoc_doc.prt_vid_setQuery(strQuery);
			cmdoc_doc.pbl_bln_executeQuery();

		//**************************************



        if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB1");
			//ADialog.error(1,null,"Document reconciliation failure.");
			return "RtnError: "+"Document not reconciled";
		}

		if (!cmdoc_doc.pbl_bln_addNewTable("MR_K_TAB2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_K_TAB2");
			//ADialog.error(1,null,"Document reconciliation failure.");
			return "RtnError: "+"Document not reconciled";
		}
//123456 SELECT MT_VOLTSPHASEWIRES AS UMRMD_VOLTSPHASEWIRES ,MR_MDI_K_TAB4.* FROM MR_MDI_K_TAB4 INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CUSTOMER_ID = CMD_CUST_ID_REF 	AND METER_SEQ = CMD_SETNO 	AND CASE WHEN METER_CAT = 0 THEN '3' ELSE METER_CAT END = CMD_METERCATEGORY INNER JOIN TBL_MD_METERTYPES ON CMD_MT_ID_REF = MT_ID
		if (!cmdoc_doc.pbl_bln_addNewTable("MR_MDI_K_TAB4","SELECT MT_VOLTSPHASEWIRES AS UMRMD_VOLTSPHASEWIRES ,MR_MDI_K_TAB4.* FROM MR_MDI_K_TAB4 INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CUSTOMER_ID = CMD_CUST_ID_REF 	AND METER_SEQ = CMD_SETNO 	AND CASE WHEN METER_CAT = 0 THEN '3' ELSE METER_CAT END = CMD_METERCATEGORY INNER JOIN TBL_MD_METERTYPES ON CMD_MT_ID_REF = MT_ID WHERE MR_K_TAB1_ID =  "+m_int_recID+""))
		{
			System.out.println("**** Error in adding new table MR_MDI_K_TAB4");
			//ADialog.error(1,null,"Document reconciliation failure.");
			return "RtnError: "+"Document not reconciled";
		}

        if (cmdoc_doc != null)
		{
			if (pbl_bln_reconcile(cmdoc_doc))
			{
				m_pi_ProcessInfo.refreshWindow(0);
		        m_pi_ProcessInfo.refreshWindow(1);
				m_pi_ProcessInfo.refreshWindow(2);

				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");
				CmEnv.getBillHistoryClassValue (int_doc_id);

				if (int_doc_type == 4 )
				{
					strQuery="update mr_k_tab2 set ISOVERLOOKED = 'Y' where  EXCEPTIONS is not null and MR_K_TAB1_ID = "+m_int_recID;

				}
				else
				{
					strQuery="update mr_mdi_k_tab4 set ISOVERLOOKED = 'Y' where  EXCEPTIONS is not null and MR_K_TAB1_ID = "+m_int_recID;
				}
				cmdoc_doc.prt_vid_setQuery(strQuery);
				cmdoc_doc.pbl_bln_executeQuery();

                //ADialog.info(1,null,"Document reconciled successfully.");
				return "Document reconciled successfully";
			}
			else
            {
                cmdoc_doc.pbl_vid_removeTable("MR_K_TAB1");
				cmdoc_doc.pbl_vid_removeTable("MR_K_TAB2");
				cmdoc_doc.pbl_vid_removeTable("MR_MDI_K_TAB4");
				CmEnv.getBillHistoryClassValue (int_doc_id);

				//ADialog.error(1,null,"Document reconciliation failure.");
                return "RtnError: "+"Document not reconciled successfully";
            }
		}
		else
			return "Document not created";

	}

	if (int_pid == 1001190 )
	{

		System.out.println("******************** SELECT ERROR IS CLICKED");

		cmdoc_doc= new pbl_cls_CMDocument();

		String strQuery = "Update MR_K_TAB2 SET ISOVERLOOKED = 'Y' Where NOT EXCEPTIONS IS NULL  and MR_K_TAB1_ID = "+m_int_recID;

		cmdoc_doc.prt_vid_setQuery(strQuery);
		cmdoc_doc.pbl_bln_executeQuery();
		m_pi_ProcessInfo.refreshWindow(1);

		return "";
	}

	if (int_pid == 1001453 || int_pid == 1001465)// 1001453(32) 1001465(191) Re-generate Pre-enter from MR Control Pannel
	{

		System.out.println("****** Re-generate Pre-enter ******");
		int int_doc_id = 0, int_tab2_id = 0;
		cmdoc_doc= new pbl_cls_CMDocument();

		str_query = "SELECT DOC_ID,MR_CP_TAB2_ID FROM MR_CP_TAB2 WHERE MR_DOCS_ID_REF = 17 AND ISSELECTED = 'Y' AND MR_CP_TAB1_ID = "+m_int_recID;
		cmdoc_doc.pbl_bln_addNewTable("MRRECONCILE", str_query);

		while (cmdoc_doc.pbl_bln_isNextRowAvailable("MRRECONCILE"))
		{
			int_doc_id = 0;
			int_tab2_id = 0;

			try
			{
				if (cmdoc_doc.pbl_bln_isColAvailable("MRRECONCILE", "DOC_ID"))
					int_doc_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MRRECONCILE","DOC_ID"));
				else
				{
					int_doc_id = -1;
				}
				if (cmdoc_doc.pbl_bln_isColAvailable("MRRECONCILE", "MR_CP_TAB2_ID"))
					int_tab2_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MRRECONCILE","MR_CP_TAB2_ID"));
				else
				{
					int_tab2_id = -1;
				}

			}
			catch(Exception e)
			{
				e.printStackTrace();
			}
			if (! cmdoc_doc.pbl_bln_StartTransaction())
			{
				System.out.println("Transaction not started.------>FNC_REGENRATE_MR_PREENTER("+int_doc_id+","+ m_int_recID +")");
				continue;
			}
			System.out.println("{ ? = call FNC_REGENRATE_MR_PREENTER("+int_doc_id+","+ m_int_recID +") }");
			String str_return = cmdoc_doc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_REGENRATE_MR_PREENTER("+int_doc_id+","+ m_int_recID +") }");
			if(!str_return.equals("1"))
			{
				System.out.println("Pre-enter Re-generation");
				return "RtnError: Pre-enter Re-generation Failure\n"+str_return;
			}

			if(cmdoc_doc.pbl_bln_CommitTransaction())
			{
				System.out.println("CommitTransaction");
			}
			else if(cmdoc_doc.pbl_bln_RollbackTransaction())
			{
				System.out.println("RollbackTransaction");
			}

		}
		cmdoc_doc.pbl_vid_removeTable("MRRECONCILE");
		return "MR Re-generated Successfully";
	}
	/*
	if (int_pid == 1001453 || int_pid == 1001465)// 1001453(32) 1001465(191) Provisionally Reconciled old version from control pannel
	{

		System.out.println("****** Provisional Reconcile MR with Master Data ******");
		int int_doc_id = 0, int_tab2_id = 0;
		pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();

		String str_query = "SELECT DOC_ID,MR_CP_TAB2_ID FROM MR_CP_TAB2 WHERE MR_DOCS_ID_REF = 2 AND ISSELECTED = 'Y' AND MR_CP_TAB1_ID = "+m_int_recID;
		cmdoc_doc.pbl_bln_addNewTable("MRRECONCILE", str_query);

		while (cmdoc_doc.pbl_bln_isNextRowAvailable("MRRECONCILE"))
		{
			int_doc_id = 0;
			int_tab2_id = 0;

			try
			{
				if (cmdoc_doc.pbl_bln_isColAvailable("MRRECONCILE", "DOC_ID"))
					int_doc_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MRRECONCILE","DOC_ID"));
				else
				{
					int_doc_id = -1;
				}
				if (cmdoc_doc.pbl_bln_isColAvailable("MRRECONCILE", "MR_CP_TAB2_ID"))
					int_tab2_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MRRECONCILE","MR_CP_TAB2_ID"));
				else
				{
					int_tab2_id = -1;
				}

			}
			catch(Exception e)
			{
				e.printStackTrace();
			}
			if (! cmdoc_doc.pbl_bln_StartTransaction())
			{
				System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
				continue;
			}
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR("+int_doc_id+") }"))
			{
				cmdoc_doc.pbl_bln_RollbackTransaction();
				continue;
			}
			str_query = "UPDATE MR_CP_TAB2 SET STATUS = 'Provisional Under Process' WHERE MR_CP_TAB2_ID = "+int_tab2_id;
			if(prv_bln_addTransaction (cmdoc_doc, str_query))
			{
				if(cmdoc_doc.pbl_bln_CommitTransaction())
				{
					System.out.println("CommitTransaction");
				}
				else if(cmdoc_doc.pbl_bln_RollbackTransaction())
				{
					System.out.println("RollbackTransaction");
				}

			}

		}

		m_pi_ProcessInfo.refreshWindow(1);
		cmdoc_doc.pbl_vid_removeTable("MRRECONCILE");
		return "";
	}
	*/
	if (int_pid == 1001547 || int_pid == 1001540)// 1001547(178) 1001540(177) Provisionally Reconciled from KeyPunch window
	{

		System.out.println("****** Provisional Reconcile MR with Master Data ******");
		int int_doc_id = 0, int_tab2_id = 0;
		cmdoc_doc= new pbl_cls_CMDocument();

		str_query = "SELECT ACR_DOC_ID_REF FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+m_int_recID;
		cmdoc_doc.pbl_bln_addNewTable("MRRECONCILE", str_query);

		while (cmdoc_doc.pbl_bln_isNextRowAvailable("MRRECONCILE"))
		{
			int_doc_id = 0;
			try
			{
				if (cmdoc_doc.pbl_bln_isColAvailable("MRRECONCILE", "ACR_DOC_ID_REF"))
					int_doc_id=Integer.parseInt((String)cmdoc_doc.pbl_str_getData("MRRECONCILE","ACR_DOC_ID_REF"));
				else
				{
					int_doc_id = -1;
				}

			}
			catch(Exception e)
			{
				e.printStackTrace();
			}
			if (! cmdoc_doc.pbl_bln_StartTransaction())
			{
				System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
				continue;
			}
			if(!cmdoc_doc.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_PRO_MR("+int_doc_id+","+ m_int_recID +") }"))
			{
				cmdoc_doc.pbl_bln_RollbackTransaction();
				return "RtnError: Provisional Reconciliation Failure.";
			}

			if(cmdoc_doc.pbl_bln_CommitTransaction())
			{
				System.out.println("CommitTransaction");
			}
			else if(cmdoc_doc.pbl_bln_RollbackTransaction())
			{
				System.out.println("RollbackTransaction");
				return "RtnError: Provisional Reconciliation Failure.";
			}
			m_pi_ProcessInfo.refreshWindow(0);
	        m_pi_ProcessInfo.refreshWindow(1);
			m_pi_ProcessInfo.refreshWindow(2);
			return "Provisional Reconciled Successfully";

		}

		m_pi_ProcessInfo.refreshWindow(1);
		cmdoc_doc.pbl_vid_removeTable("MRRECONCILE");
		return "";
	}


	return "Nothing to Do in process ";
}// end of doIt()


/////////////////////////////////////////////////////////
public boolean pbl_bln_generateMRPreEnter1(int p_int_docID, int p_int_recordID, pbl_cls_CMDocument p_doc_userData)// for Pre-enter creation on form level
{

	int int_doc_id;
	int int_batch_no=-1,int_subdiv=-1, int_parentLink=-1;
	String str_doc_type="",str_query="",billing_cycle;
	int int_totalRecords=0;
	Hashtable hshtbl_umrdID = new Hashtable();
	int_doc_id = p_int_docID;
	if (int_doc_id==-1)
	{
		System.out.println("Invalid Document ID in pbl_bln_generateMRPreEnter1");
		return false;
	}//end of if

	if (p_doc_userData == null)
		return false;
	try
	{
		str_query="select doc_docs_id_ref from  tbl_doc_index  ";
		str_query+="where doc_id = "+ int_doc_id;
		p_doc_userData.prt_vid_setQuery(str_query);
		try
		{
			int int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			if (! (int_doc_status==1))
			{
				System.out.println("Document already created/genereated------>pbl_vid_generateMRPreEnter()");
				return false;
			}
			str_query="SELECT ou_id,b_id FROM mr_pe_tab1 "+
			" inner join tbl_md_batches on BATCHNO =b_no "+
			" inner join TBL_MD_OPERATIONUNITS on SUBDIV = ou_code "+
			" WHERE mr_pe_id ="+p_int_recordID;

			p_doc_userData.prt_vid_setQuery(str_query);
			int_batch_no = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
			int_subdiv = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			str_query="select doct_name from tbl_doc_types inner join tbl_doc_index on doct_id = doc_doct_id_ref where doc_id = "+ p_int_docID;
			p_doc_userData.prt_vid_setQuery(str_query);
			str_doc_type = p_doc_userData.pbl_bln_executeQuery(1);
		}
		catch(Exception e)
		{
			System.out.println("pbl_vid_generateMRPreEnter()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");return false;
		}

		System.out.println(str_query);
		System.out.println("pbl_vid_generateMRPreEnter() documentid="+int_doc_id);

		if (! p_doc_userData.pbl_bln_StartTransaction())
		{
			System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
			return false;
		}
		str_query="delete from mr_pe_tab1 where MR_PE_ID = "+ p_int_recordID;
		//str_query="delete from mr_pe_tab1 ";
		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		str_query="delete from mr_pe_tab2 where MR_PE_ID = "+ p_int_recordID;
		//str_query="delete from mr_pe_tab2 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		str_query="delete from mr_mdi_pe_tab4 where MR_PE_ID = "+ p_int_recordID;
		//str_query="delete from mr_mdi_pe_tab4 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		str_query="delete from mr_pe_tab3 where MR_PE_ID = "+ p_int_recordID;
		//str_query="delete from mr_pe_tab3 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		String	str_dquery=" select cust_id from tbl_md_customers ";
		str_dquery+="where  cust_b_id_ref=  "+ int_batch_no+" ";
		str_dquery+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status in (-3,-2,0,1,3,2)  ";
		if (str_doc_type.equalsIgnoreCase("General"))
		{
			str_dquery+="and cust_connectiontype='1'";
		}
		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
		{
			str_dquery+="and cust_connectiontype='2'";
		}
		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
		{
			str_dquery+="and cust_connectiontype='3'";
		}

		str_query="delete from tbl_doc_entities where DOCE_CUST_ID_REF in ("+str_dquery+") and  DOCE_DOC_ID_REF= "+int_doc_id+" ";//"+Integer.parseInt(p_doc_userData.pbl_str_getData("dataformrpetab2","cust_id"))+" and DOCE_CONSUMERNO = "+Integer.parseInt(p_doc_userData.pbl_str_getData("dataformrpetab2","refNO"))+" and  DOCE_DOC_ID_REF= "+int_doc_id+" ";
		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}


//		str_query="insert into tbl_doc_entities (DOCE_F_ID_REF, DOCE_CUST_ID_REF, DOCE_CONSUMERNO, DOCE_DEF_ID_REF, DOCE_B_ID_REF, DOCE_OU_ID_REF, DOCE_DOC_ID_REF) ";
//		str_query+=" select f_id,cust_id,cust_consumerno,0,"+int_batch_no+","+int_subdiv+","+int_doc_id+" from CustomerMeterView  ";
//		str_query+="where   cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status in (-3,-2,0,1,3)  ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+="and cust_connectiontype='1'";
//			str_query+=" and CMD_METERSTATUS in (0,1,2,3,4,6,7,8)" ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+="and cust_connectiontype='2'";
//			str_query+=" and CMD_METERSTATUS in (0,4,6,8) " ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+="and cust_connectiontype='3'";
//			str_query+=" and CMD_METERSTATUS in (0,4,6,8) " ;
//		}


		str_query = "INSERT INTO tbl_doc_entities ( "
					+" DOCE_F_ID_REF, DOCE_CUST_ID_REF, DOCE_CONSUMERNO, DOCE_DEF_ID_REF, DOCE_B_ID_REF, "
					+" DOCE_OU_ID_REF, DOCE_DOC_ID_REF) "
					+" select DOCE_F_ID_REF,CUST_ID,CUST_CONSUMERNO,0,DOCE_B_ID_REF, "
					+" DOCE_OU_ID_REF,DOC_ID  "
					+" FROM tbl_doc_index  "
					+" inner join tbl_doc_entities on DOC_ID = DOCE_DOC_ID_REF AND DOCE_CUST_ID_REF = 0  "
					+" inner join tbl_md_customers on DOCE_OU_ID_REF = CUST_OU_ID_REF AND DOCE_B_ID_REF = CUST_B_ID_REF "
					+" WHERE cust_status in (-3,-2,0,1,3,2) AND LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%' AND doc_id = "+int_doc_id;

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

    	str_query=" INSERT INTO tbl_mrdetail  "+
				  " (UMRD_ID,UMRD_CUST_ID_REF,UMRD_CONSUMERNO,UMRD_TOTALNOOFSETS,UMRD_UNITSTOBEBILLED,"+
				  "	UMRD_REMARKS,UMRD_TRF_ID_REF,UMRD_LOAD,UMRD_VERSION,UMRD_CUSTOMERSTATUS,UMRD_DOC_ID_REF)"+
				  " SELECT UMRD_ID.nextval "+
				  " ,cust_id,cust_CONSUMERNO,"+
				  //"	(select max(cmd_setno) from tbl_md_customermeterdetails where cmd_cust_id_ref = cust_id and CMD_METERSTATUS in (0,1,2,3,4,6,7,8) ),"+
				  " NVL(CMD_SETNO,1),"+
				  "	0,"+
				  " 'From CMSM',cust_trf_id_ref,cust_load,DOC_CURRENTVERSION,cust_status,doc_id "+
				  "	FROM tbl_doc_index  "+
				  "	inner join tbl_doc_entities on doce_doc_id_ref = doc_id AND doce_cust_id_ref = 0 AND doc_id =  "+int_doc_id+""+
				  "	inner join tbl_md_customers on cust_b_id_ref = doce_b_id_ref AND cust_ou_id_ref = doce_OU_id_ref  AND ((cust_connectiontype = 3 AND doc_doct_id_ref = 6 ) or (cust_connectiontype = 2 AND doc_doct_id_ref = 5 ) or (cust_connectiontype = 1 AND doc_doct_id_ref = 4 )) "+
				  "	inner join tbl_md_operationunits on  ou_id = cust_ou_id_ref " +
			 	  "	inner join tbl_md_batches on  b_id = cust_b_id_ref "+
			 	  " LEFT OUTER JOIN (SELECT CMD_CUST_ID_REF,MAX(CMD_SETNO) AS CMD_SETNO "+
				  "			FROM TBL_MD_CUSTOMERMETERDETAILS  "+
					"		INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = CMD_CUST_ID_REF "+
					"		WHERE (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = "+int_doc_id+" AND DOCE_CUST_ID_REF = 0) "+
					"		AND ((CUST_STATUS IN (0,1,3) AND CMD_METERSTATUS IN (0,1,2,3,4,6,7,8)) OR (CUST_STATUS IN (-2,2,-3) AND CMD_METERSTATUS = -2 )) "+
					"		GROUP BY CMD_CUST_ID_REF) ON CMD_CUST_ID_REF = CUST_ID "+
				  " WHERE LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%' ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}


//		str_query="insert into tbl_mrdetail(UMRD_ID, UMRD_CUST_ID_REF, UMRD_CONSUMERNO,UMRD_TOTALNOOFSETS,UMRD_UNITSTOBEBILLED, UMRD_REMARKS,UMRD_TRF_ID_REF, UMRD_LOAD,  UMRD_VERSION,  UMRD_CUSTOMERSTATUS,  UMRD_DOC_ID_REF) ";
//		str_query+="  select umrd_id.nextval,cust_id,cust_consumerno,( select max(cmd_setno) from tbl_md_customermeterdetails where cmd_cust_id_ref = cust_id and CMD_METERSTATUS in (0,1,2,3,4,6,7,8) ),0,'',cust_trf_id_ref,cust_load,1,CUST_STATUS,"+int_doc_id+" from  tbl_md_customers ";//select max(cmd_setno) from tbl_md_customermeterdetails where cmd_cust_id_ref = cust_id
//		str_query+="where  cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status in (-3,-2,0,1,3)  ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+="and cust_connectiontype='1'";
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+="and cust_connectiontype='2'";
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+="and cust_connectiontype='3'";
//		}

	pbl_cls_CMDocument cmdoc_doc= new pbl_cls_CMDocument();

	str_query  = "SELECT DOC_BILLCYC_ID_REF FROM  TBL_DOC_INDEX WHERE DOC_ID = "+ int_doc_id;

	   cmdoc_doc.prt_vid_setQuery(str_query);
	   int int_billcyc_id = 0;
	   try
	   {
	   		int_billcyc_id = Integer.parseInt(cmdoc_doc.pbl_bln_executeQuery(1));
	   }
	   catch(Exception ex)
	   {
	   	ex.printStackTrace();
		return false;
	   }



	str_query = " INSERT INTO tbl_mrmeterdetail ( UMRMD_ID,"
				+" UMRMD_SETNO, "
				+" UMRMD_METERCATEGORY, "
				+" UMRMD_PRESENTREADING, "
				+" UMRMD_PREVIOUSREADING, "
				+" UMRMD_PREVOUSMETERSTATUS, "
				+" UMRMD_METERNUBER, "
				+" UMRMD_VOLTSPHASEWIRES, "
				+" UMRMD_METERSTATUS, "
				+" UMRMD_RESETNO, "
				+" UMRMD_UNITSADJUSTED, "
				+" UMRMD_UNITSADVANCED, "
				+" UMRMD_MULTIPLYINGFACTOR,  "
				+" UMRMD_CONSUMPTIONCODE, "
				+" UMRMD_UMRD_ID_REF, "
				+" UMRMD_UNITSADJUSTMENTREASON, "
				+" UMRMD_F_ID_REF, 	 "
				+" UMRMD_UNITSTOBEBILLED, "
				+" UMRMD_CMD_METER_ID_REF, "
				+" UMRMD_ISOVERLOOKED, "
				+" UMRMD_CORRESPONDINGMONTHUNITS, "
				+" UMRMD_PREVIOUSMONTHUNITS, "
				+" UMRMD_METERRANGE, "
				+" UMRMD_LOCKTIMEREAD,UMRMD_DEFECTIVEAGE,UMRMD_PREVIOUS_RESETNO )  "
				+" SELECT 	 "
				+" UMRMD_ID.nextval, "
				+" CMD_SETNO, "
				+" CMD_METERCATEGORY,  "
				+" case when cust_status = 2 then CMD_PRESENTREADING else 0 end , "
				+" CMD_PRESENTREADING, "
				+" case when cust_status in (-3,-2,2) then 9 else CMD_METERSTATUS end, "
				+" CMD_METERNUMBER, "
				+" MT_VOLTSPHASEWIRES ,  "
				+" case when cust_status in (-3,-2,2) then 9 else (CASE WHEN CUST_CONNECTIONTYPE = 1 AND CMD_METERSTATUS = 6 THEN 6 WHEN CUST_CONNECTIONTYPE > 1 AND CMD_METERSTATUS = 4 THEN 4 ELSE 0 END)  END	, 	 "
				+" 0, "
				+" 0, "
				+" 0, "
				+" CMD_MULTIPLYINGFACTOR, "
				+" 0 ,  "
				+" UMRD_ID, "
				+" '', "
				+" CMD_F_ID_REF,  "
				+" 0, 	 "
				+" CMD_METER_ID, "
				+" 0,"
				//+" NVL((SELECT MAX(UMRMD_UNITSTOBEBILLED) FROM TBL_MRMETERDETAIL INNER JOIN VU_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
				//+" WHERE UMRMD_CONSUMPTIONCODE NOT IN (CASE WHEN UMRMD_METERCATEGORY = 2 THEN -1 ELSE 1 END,4,6,7) AND UMRMD_METERCATEGORY = CMD_METERCATEGORY AND UMRMD_SETNO = CMD_SETNO AND UMRD_CUST_ID_REF = CUST_ID AND UMRD_BILLCYC_ID_REF = "+ (int_billcyc_id - 12) +"),0), "

				//+" NVL((SELECT MAX(UMRMD_UNITSTOBEBILLED) FROM TBL_MRMETERDETAIL INNER JOIN VU_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
				//+" WHERE UMRMD_CONSUMPTIONCODE NOT IN (4,6,7) AND UMRMD_METERCATEGORY = CMD_METERCATEGORY AND UMRMD_SETNO = CMD_SETNO AND UMRD_CUST_ID_REF = CUST_ID AND UMRD_BILLCYC_ID_REF = "+ (int_billcyc_id - 12) +"),0), "

				+" NVL(UMRMDH_CORS_MONTH,0) AS UMRMDH_CORS_MONTH, "
				+" NVL(UMRMDH_PRV_MONTH,0) AS UMRMDH_PRV_MONTH, "

				//+" NVL((SELECT MAX(UMRMD_UNITSTOBEBILLED) FROM TBL_MRMETERDETAIL INNER JOIN VU_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
				//+" WHERE UMRMD_METERCATEGORY = CMD_METERCATEGORY AND UMRMD_SETNO = CMD_SETNO AND UMRD_CUST_ID_REF = CUST_ID AND UMRD_BILLCYC_ID_REF = "+ (int_billcyc_id - 1) +"),0), "
				//+" 0 , "
				+" CMD_METERRANGE,CMD_LOCKTIMEREAD,CMD_DEFECTIVEAGE,CMD_RESETNO  "
				+" FROM tbl_doc_index   "
				//dlfkjlsdjkf
				+" inner join tbl_doc_entities on doce_doc_id_ref = doc_id AND doce_cust_id_ref = 0  AND doc_id =  "+int_doc_id+" "
				+" inner join tbl_md_customers on cust_b_id_ref = doce_b_id_ref AND cust_ou_id_ref = doce_OU_id_ref  "
				+" inner join tbl_mrdetail on doc_id = umrd_doc_id_ref AND DOC_CURRENTVERSION = UMRD_VERSION AND  CUST_ID = UMRD_CUST_ID_REF  "
				+" inner join tbl_md_operationunits on  ou_id = cust_ou_id_ref  "
				+" inner join tbl_md_batches on  b_id = cust_b_id_ref  "
				+" inner join tbl_md_customermeterdetails on cust_id = cmd_cust_id_ref and cmd_meterstatus >= case when cust_status in (-3,-2,2) then -2 else 0 end AND CMD_METER_ID = case when cust_status <> 2 then CMD_METER_ID else  (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = cust_id ) end  "
				+" inner join TBL_MD_METERTYPES on MT_ID = CMD_MT_ID_REF "
				+" LEFT OUTER JOIN (SELECT UMRD_CUST_ID_REF AS UMRDH_CUST_ID_REF,UMRMD_SETNO AS UMRMDH_SETNO, UMRMD_METERCATEGORY AS UMRMDH_METERCATEGORY, "
				+" 		MAX(CASE WHEN UMRD_BILLCYC_ID_REF =  ("+int_billcyc_id+" - 12) AND UMRMD_CONSUMPTIONCODE NOT IN (4,6,7) THEN UMRMD_UNITSTOBEBILLED END) AS UMRMDH_CORS_MONTH, "
				+" 		MAX(CASE WHEN UMRD_BILLCYC_ID_REF =  ("+int_billcyc_id+" - 1) THEN UMRMD_UNITSTOBEBILLED END) AS UMRMDH_PRV_MONTH "
				+" 		FROM TBL_MRMETERDETAIL  "
				+" 		INNER JOIN VU_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
				+" 		INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF AND (CUST_B_ID_REF,CUST_OU_ID_REF) = (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = "+int_doc_id+" AND DOCE_CUST_ID_REF = 0) "
				+" 		WHERE  UMRD_BILLCYC_ID_REF = ("+int_billcyc_id+" - 12) OR UMRD_BILLCYC_ID_REF = ("+int_billcyc_id+" - 1) "
				+" 		GROUP BY UMRD_CUST_ID_REF,UMRMD_SETNO,UMRMD_METERCATEGORY) ON UMRDH_CUST_ID_REF = CMD_CUST_ID_REF AND UMRMDH_SETNO = CMD_SETNO AND UMRMDH_METERCATEGORY = CMD_METERCATEGORY "

				+" WHERE LPAD(CUST_CONSUMERNO,7,0) NOT LIKE '888%' ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

//		str_query="insert into tbl_mrmeterdetail(UMRMD_CMD_METER_ID_REF,UMRMD_ID,UMRMD_SETNO, UMRMD_METERCATEGORY,UMRMD_PRESENTREADING,UMRMD_METERSTATUS ,UMRMD_RESETNO ,UMRMD_UNITSADJUSTED ,UMRMD_UNITSADVANCED ,UMRMD_MULTIPLYINGFACTOR ,UMRMD_CONSUMPTIONCODE ,UMRMD_UMRD_ID_REF ,UMRMD_UNITSADJUSTMENTREASON ,UMRMD_F_ID_REF,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE,UMRMD_LOCKTIMEREAD) ";
//		str_query+=" select cmd_meter_id,UMRMD_ID.nextval,cmd_setno,cmd_metercategory,'',CASE WHEN CUST_CONNECTIONTYPE = 1 THEN CASE WHEN CMD_METERSTATUS = 6 THEN '6' ELSE '' END ELSE CASE WHEN CMD_METERSTATUS = 4 THEN '4' ELSE '' END END,'','','',cmd_multiplyingfactor,1,UMRD_ID,'',f_id,CMD_PRESENTREADING,CMD_METERSTATUS,CMD_METERNUMBER,MT_VOLTSPHASEWIRES,(SELECT umrmd_unitstobebilled FROM UNITSBILLEDVIEWGENRAL  WHERE UNITSBILLEDVIEWGENRAL.umrd_cust_id_ref = cust_id  AND UNITSBILLEDVIEWGENRAL.umrmd_setno = cmd_setno AND UNITSBILLEDVIEWGENRAL.UMRMD_METERCATEGORY = 1),(select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL_PRVMON  WHERE UNITSBILLEDVIEWGENRAL_PRVMON.umrd_cust_id_ref = cust_id AND UNITSBILLEDVIEWGENRAL_PRVMON.umrmd_setno = cmd_setno AND UNITSBILLEDVIEWGENRAL_PRVMON.UMRMD_METERCATEGORY = 1),CMD_METERRANGE,CMD_LOCKTIMEREAD  from  CustomerMeterView ";
//		str_query+=" inner join tbl_mrdetail on  UMRD_cust_id_ref = cust_id and UMRD_doc_id_ref ="+int_doc_id+" ";
//		str_query+=" where cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+=" and cust_ou_id_ref =  " + int_subdiv +" and cust_status in (-3,-2,0,1,3)  ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+=" and cust_connectiontype='1'";
//			str_query+=" and CMD_METERSTATUS in (0,1,2,3,4,6,7,8)" ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+=" and cust_connectiontype='2'";
//			str_query+=" and CMD_METERSTATUS in (0,4,6,8) " ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+=" and cust_connectiontype='3'";
//			str_query+=" and CMD_METERSTATUS in (0,4,6,8) " ;
//		}



		//******************** For Disconnected Customers ***************************

//		str_query="insert into tbl_doc_entities (DOCE_F_ID_REF, DOCE_CUST_ID_REF, DOCE_CONSUMERNO, DOCE_DEF_ID_REF, DOCE_B_ID_REF, DOCE_OU_ID_REF, DOCE_DOC_ID_REF) ";
//		str_query+=" select f_id,cust_id,cust_consumerno,0,"+int_batch_no+","+int_subdiv+","+int_doc_id+" from CustomerMeterView  ";
//		str_query+="where   cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status = 2  ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+="and cust_connectiontype='1'";
//			str_query+=" and CMD_METERSTATUS = -2" ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+="and cust_connectiontype='2'";
//			str_query+=" and CMD_METERSTATUS = -2 " ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+="and cust_connectiontype='3'";
//			str_query+=" and CMD_METERSTATUS = -2 " ;
//		}
//
//
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//		str_query="insert into tbl_mrdetail(UMRD_ID, UMRD_CUST_ID_REF, UMRD_CONSUMERNO,UMRD_TOTALNOOFSETS,UMRD_UNITSTOBEBILLED, UMRD_REMARKS,UMRD_TRF_ID_REF, UMRD_LOAD,  UMRD_VERSION,  UMRD_CUSTOMERSTATUS,  UMRD_DOC_ID_REF) ";
//		str_query+="  select umrd_id.nextval,cust_id,cust_consumerno,1,0,'',cust_trf_id_ref,cust_load,1,CUST_STATUS,"+int_doc_id+" from  tbl_md_customers ";//select max(cmd_setno) from tbl_md_customermeterdetails where cmd_cust_id_ref = cust_id
//		str_query+="where  cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status = 2 ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+="and cust_connectiontype='1'";
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+="and cust_connectiontype='2'";
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+="and cust_connectiontype='3'";
//		}
//
//		System.out.println("*=*=*=*=*=*=*=*=*=*=*= =*=*=**=*=*=*=*=*=*=**=*= =*=*=*=*=*=**=*=*=*=*=*=");
//		System.out.println(" ===== "+str_query);
//		System.out.println("*=*=*=*=*=*=*=*=*=*=*= =*=*=**=*=*=*=*=*=*=**=*= =*=*=*=*=*=**=*=*=*=*=*=");
//
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//		str_query="insert into tbl_mrmeterdetail(UMRMD_CMD_METER_ID_REF,UMRMD_ID,  UMRMD_SETNO, UMRMD_METERCATEGORY,UMRMD_PRESENTREADING,UMRMD_METERSTATUS ,UMRMD_RESETNO ,UMRMD_UNITSADJUSTED ,UMRMD_UNITSADVANCED ,UMRMD_MULTIPLYINGFACTOR ,UMRMD_CONSUMPTIONCODE ,UMRMD_UMRD_ID_REF ,UMRMD_UNITSADJUSTMENTREASON ,UMRMD_F_ID_REF,UMRMD_UNITSTOBEBILLED,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE) ";
//		str_query+=" select cmd_meter_id,UMRMD_ID.nextval,cmd_setno,cmd_metercategory,CMD_PRESENTREADING,9,'','',0,cmd_multiplyingfactor,1,UMRD_ID,'',f_id,0,CMD_PRESENTREADING,9,CMD_METERNUMBER,MT_VOLTSPHASEWIRES,(SELECT umrmd_unitstobebilled FROM UNITSBILLEDVIEWGENRAL  WHERE UNITSBILLEDVIEWGENRAL.umrd_cust_id_ref = cust_id  AND UNITSBILLEDVIEWGENRAL.umrmd_setno = cmd_setno AND UNITSBILLEDVIEWGENRAL.UMRMD_METERCATEGORY = 1),(select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL_PRVMON  WHERE UNITSBILLEDVIEWGENRAL_PRVMON.umrd_cust_id_ref = cust_id AND UNITSBILLEDVIEWGENRAL_PRVMON.umrmd_setno = cmd_setno AND UNITSBILLEDVIEWGENRAL_PRVMON.UMRMD_METERCATEGORY = 1),CMD_METERRANGE from  CustomerMeterView ";
//		str_query+=" inner join tbl_mrdetail on  UMRD_cust_id_ref = cust_id and UMRD_doc_id_ref ="+int_doc_id+" ";
//		str_query+=" where cust_b_id_ref=  "+ int_batch_no+" ";
//		str_query+=" and cust_ou_id_ref =  " + int_subdiv +" and cust_status = 2 AND CMD_METER_ID = (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 AND I.CMD_METERCATEGORY = 1 AND I.CMD_CUST_ID_REF = CustomerMeterView.CUST_ID )  ";
//		if (str_doc_type.equalsIgnoreCase("General"))
//		{
//			str_query+=" and cust_connectiontype='1'";
//			str_query+=" and CMD_METERSTATUS = -2" ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
//		{
//			str_query+=" and cust_connectiontype='2'";
//			str_query+=" and CMD_METERSTATUS = -2 " ;
//		}
//		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
//		{
//			str_query+=" and cust_connectiontype='3'";
//			str_query+=" and CMD_METERSTATUS = -2 " ;
//		}
//
//		System.out.println("*=*=*=*=*=*=*=*=*=*=*= =*=*=**=*=*=*=*=*=*=**=*= =*=*=*=*=*=**=*=*=*=*=*=");
//		System.out.println(" ===== "+str_query);
//		System.out.println("*=*=*=*=*=*=*=*=*=*=*= =*=*=**=*=*=*=*=*=*=**=*= =*=*=*=*=*=**=*=*=*=*=*=");
//
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//

		//******************** End of Disconnected Customers*********************

		str_query="delete from tbl_mrmaster where UMRM_DOC_ID_REF = "+int_doc_id;

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		String str_Countquery =" select count(*) from tbl_md_customers inner join  tbl_md_customermeterdetails  on  tbl_md_customers.cust_id=tbl_md_customermeterdetails.cmd_cust_id_ref  ";
		str_Countquery+="where cust_b_id_ref=  "+ int_batch_no+" ";
		str_Countquery+="and cust_ou_id_ref =  " + int_subdiv +" and cust_status in (-3,-2,0,1,3,2)  ";
		if (str_doc_type.equalsIgnoreCase("General"))
		{
			str_Countquery+="and cust_connectiontype='1'";
			str_Countquery+=" and CMD_METERSTATUS in (0,1,2,3,4,6,7,8)" ;
		}
		else if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
		{
			str_Countquery+="and cust_connectiontype='2'";
			str_Countquery+=" and CMD_METERSTATUS in (0,4,6,8) " ;
		}
		else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
		{
			str_Countquery+="and cust_connectiontype='3'";
			str_Countquery+=" and CMD_METERSTATUS in (0,4,6,8) " ;
		}

		str_query="insert into tbl_mrmaster (UMRM_VERSION,UMRM_DOC_ID_REF,UMRM_NOOFMRRECORDS,UMRM_MRRECORDSENTERED,UMRM_NOOFEXCEPTIONS,UMRM_TOTALUNITS) values(1,"+int_doc_id+",(SELECT COUNT(*) FROM TBL_MRDETAIL WHERE UMRD_DOC_ID_REF = "+int_doc_id+"),0,0,0 ) ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		str_query="update tbl_doc_index set doc_docs_id_ref=17 where doc_id="+int_doc_id;

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}


		str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
		str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",0,'Pre-enter Generated',17,17)";
		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		return true;

	}
	catch(Exception e)
	{
		System.out.println("Error in DB connection in ********** loadMRpreenterData()\n"); e.printStackTrace();
		if(p_doc_userData.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}
	}




}//end of loadDataInMRPreEnter()



/////////////////////////////////////////////////////////
private int prv_int_reconcile(pbl_cls_CMDocument p_doc_userData,int p_int_docID)
{
	String str_query="";
	int int_prv_ms,int_prs_ms,int_prs_mr,int_prv_mr,int_m_range,int_advanceunits=-1,int_trf,umrmd_id,int_custID,int_unitstobebilled, int_corrMonthUnits, int_setno, int_category;
	int int_doc_type=0, int_doc_id=0,int_VOLTSPHASEWIRES = -1;
	float flt_mf=0.0f;
	float flt_prs_mr=-1,flt_prv_mr=-1,flt_advanceunits=-1;

	int int_serious_errors=0,int_warning_errors=0;
	int int_prv_resetno=-1,int_prs_resetno=-1, int_isoverlooked=0,intlocktimeread = 0;

	String str_Cat="";
	String str_table_name,str_table_id_name,str_doc_type;

	str_query = "SELECT DOC_DOCT_ID_REF, DOC_ID FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_docID ;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
        int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));

	}catch(Exception e)
	{
        System.out.println("***** Error in getting document type from prv_int_reconcile()");
        return -1;
	}
	str_query= 	"  SELECT "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_ID, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_SETNO, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_METERCATEGORY, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_PRESENTREADING, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_METERSTATUS, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_RESETNO, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_UNITSADJUSTED, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_UNITSADVANCED, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_MULTIPLYINGFACTOR, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_CONSUMPTIONCODE, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_UMRD_ID_REF, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_UNITSADJUSTMENTREASON, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_F_ID_REF, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_UNITSTOBEBILLED, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_CMD_METER_ID_REF, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_ISOVERLOOKED, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_VOLTSPHASEWIRES, "
				+" OUTER_TBL_MRMETERDETAIL.UMRMD_LOCKTIMEREAD, "
				+" OUTER_TBL_MRDETAIL.UMRD_CUST_ID_REF, "
				+" CMD_PRESENTREADING AS UMRMD_PREVIOUSMETERREADING, "
				+" CMD_METERSTATUS AS UMRMD_PREVIOUSMETERSTATUS, "
				+" CMD_METERRANGE AS UMRMD_METERRANGE, "
				+" CMD_RESETNO AS UMRMD_PREVIOUSRESETNO, "
				+" OUTER_TBL_MRDETAIL.UMRD_TRF_ID_REF, "
				+" (select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL "
				+" WHERE OUTER_TBL_MRDETAIL.umrd_cust_id_ref =UNITSBILLEDVIEWGENRAL.umrd_cust_id_ref AND UNITSBILLEDVIEWGENRAL.umrmd_setno = OUTER_TBL_MRMETERDETAIL.umrmd_setno AND UNITSBILLEDVIEWGENRAL.UMRMD_METERCATEGORY = OUTER_TBL_MRMETERDETAIL.UMRMD_METERCATEGORY "
				+" "
				+" ) AS UMRMD_CORRESPONDINGMONTHUNITS, "
				+" (select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL_PRVMON "
				+" WHERE OUTER_TBL_MRDETAIL.umrd_cust_id_ref =UNITSBILLEDVIEWGENRAL_PRVMON.umrd_cust_id_ref AND UNITSBILLEDVIEWGENRAL_PRVMON.umrmd_setno = OUTER_TBL_MRMETERDETAIL.umrmd_setno AND UNITSBILLEDVIEWGENRAL_PRVMON.UMRMD_METERCATEGORY = OUTER_TBL_MRMETERDETAIL.UMRMD_METERCATEGORY "
				+" "
				+" ) AS UMRMD_PREVIOUSMONTHUNITS, CUST_STATUS "
				+" FROM TBL_MRMETERDETAIL OUTER_TBL_MRMETERDETAIL INNER JOIN TBL_MRDETAIL OUTER_TBL_MRDETAIL ON OUTER_TBL_MRDETAIL.UMRD_ID = OUTER_TBL_MRMETERDETAIL.UMRMD_UMRD_ID_REF "
				+" INNER JOIN TBL_MD_CUSTOMERMETERDETAILS on CMD_METER_ID = UMRMD_CMD_METER_ID_REF "
				+" INNER JOIN TBL_DOC_INDEX ON OUTER_TBL_MRDETAIL.UMRD_DOC_ID_REF = DOC_ID AND OUTER_TBL_MRDETAIL.UMRD_VERSION = DOC_CURRENTVERSION "
				+" INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = CMD_CUST_ID_REF "
				+" WHERE OUTER_TBL_MRDETAIL.UMRD_DOC_ID_REF = "+p_int_docID;

	if (int_doc_type == 4 )
	{
		str_table_name="mr_k_tab2";
		if(!p_doc_userData.pbl_bln_addNewTable(str_table_name,str_query))
			return -1;
	}
	else
	{
		str_table_name="mr_mdi_k_tab4";
		if(!p_doc_userData.pbl_bln_addNewTable(str_table_name,str_query))
			return -1;
	}

	while (p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name))
	{


		if (str_table_name.trim().equalsIgnoreCase("mr_mdi_k_tab4"))
		{
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PREVIOUSRESETNO"))
				int_prv_resetno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PREVIOUSRESETNO"));
			else int_prv_resetno = -1;
			System.out.println("int_prv_resetno = "+int_prv_resetno);
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_RESETNO"))
				int_prs_resetno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_RESETNO"));
			else int_prs_resetno = -1;
			System.out.println("int_prs_resetno = "+int_prs_resetno);

		}
		int int_prvMonthUnits=0, int_CustomerStatus=0;
		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PREVIOUSMONTHUNITS"))
			int_prvMonthUnits=Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PREVIOUSMONTHUNITS"));
		else int_prvMonthUnits = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS"))
			int_CustomerStatus=Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"CUST_STATUS"));
		else int_CustomerStatus = 0;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_ISOVERLOOKED"))
			int_isoverlooked=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_ISOVERLOOKED"));
		else int_isoverlooked = 0;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_CORRESPONDINGMONTHUNITS"))
			int_corrMonthUnits=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_CORRESPONDINGMONTHUNITS"));
		else int_corrMonthUnits = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_METERSTATUS"))
			int_prs_ms=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_METERSTATUS"));
		else int_prs_ms = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PREVIOUSMETERSTATUS"))
			int_prv_ms=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PREVIOUSMETERSTATUS"));
		else int_prv_ms = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_METERRANGE"))
			int_m_range=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_METERRANGE"));
		else int_m_range = 0;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_UNITSTOBEBILLED"))
			int_unitstobebilled=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_UNITSTOBEBILLED"));
		else int_unitstobebilled = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRD_TRF_ID_REF"))
			int_trf=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRD_TRF_ID_REF"));
		else int_trf = 0;

		if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, "UMRMD_ID"))
			umrmd_id=Integer.parseInt((String)p_doc_userData.pbl_str_getData_str(str_table_name,"UMRMD_ID"));
		else umrmd_id = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRD_CUST_ID_REF"))
			int_custID=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRD_CUST_ID_REF"));
		else int_custID = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_SETNO"))
			int_setno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_SETNO"));
		else int_setno = -1;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_METERCATEGORY"))
			int_category=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_METERCATEGORY"));
		else int_category = -1;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_MULTIPLYINGFACTOR"))
			flt_mf=Float.parseFloat((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_MULTIPLYINGFACTOR"));
		else flt_mf = 1.0f;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_VOLTSPHASEWIRES"))
			int_VOLTSPHASEWIRES=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_VOLTSPHASEWIRES"));
		else int_VOLTSPHASEWIRES = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_LOCKTIMEREAD"))
				intlocktimeread=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_LOCKTIMEREAD"));
		else intlocktimeread = 0;


		MRChecks obj_MRChecks =null;

		MDI_MRChecks obj_MDI_MRChecks =null;



		if (int_doc_type == 4)
		{
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PRESENTREADING"))
				int_prs_mr=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PRESENTREADING"));
			else int_prs_mr = -1;
			System.out.println("int_prs_mr = "+int_prs_mr);
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PREVIOUSMETERREADING"))
				int_prv_mr=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PREVIOUSMETERREADING"));
			else int_prv_mr = -1;

			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_UNITSADVANCED"))
				int_advanceunits=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_UNITSADVANCED"));
			else int_advanceunits = -1;

			//******** updated(26062009) **********

			if (int_prv_ms == 4 && (int_prs_ms == 0 || int_prs_ms == 3) )
			{
		    	int_prv_mr = intlocktimeread;
			}

			obj_MRChecks = new MRChecks(int_prv_ms,int_prs_ms,int_prs_mr,int_prv_mr,int_m_range,int_advanceunits,flt_mf,int_trf,int_custID,int_corrMonthUnits,int_setno, int_doc_id,int_prvMonthUnits, int_CustomerStatus);
		}
		else
		{


			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PRESENTREADING"))
				flt_prs_mr=Float.parseFloat((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PRESENTREADING"));
			else flt_prs_mr = -1;

			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_PREVIOUSMETERREADING"))
				flt_prv_mr=Float.parseFloat((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_PREVIOUSMETERREADING"));
			else flt_prv_mr = -1;

			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_UNITSADVANCED"))
					flt_advanceunits=Float.parseFloat((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_UNITSADVANCED"));
			else flt_advanceunits = -1;

		    //******** updated(26062009) **********

			if (int_category == 3)
			{
				System.out.println("in mdi if-else obj_MRChecks");
				obj_MDI_MRChecks = new MDI_MRChecks(int_prv_ms,int_prs_ms,flt_prs_mr,flt_prv_mr,int_m_range,flt_advanceunits,flt_mf,int_trf,int_custID,int_category+"",int_prs_resetno,int_corrMonthUnits,int_setno, int_doc_id,int_VOLTSPHASEWIRES);

			}
			else
			{
				System.out.println("in mdi else obj_MRChecks");
				obj_MDI_MRChecks = new MDI_MRChecks(flt_prs_mr,int_prv_ms,int_prs_ms,flt_prv_mr,int_m_range,flt_advanceunits,flt_mf,int_trf,int_custID,int_category+"",int_corrMonthUnits,int_setno, int_doc_id,int_VOLTSPHASEWIRES);
			}


		}

		cls_OutCome m_obj_OutCome;
		if (int_doc_type == 4)
		{
		 	m_obj_OutCome= obj_MRChecks.pbl_cls_OC_performMRChecks();
		}
		else
			m_obj_OutCome= obj_MDI_MRChecks.pbl_cls_OC_performMRChecks();
		System.out.println("Outcome \n"+m_obj_OutCome.toString());

		if (int_doc_type == 4)
		{
			if (m_obj_OutCome.pbl_int_getUnitsToBeBilled() == int_unitstobebilled && m_obj_OutCome.pbl_int_getUnitsToBeBilled() == int_advanceunits)
				continue;
		}
		else
		{
			if (m_obj_OutCome.pbl_int_getUnitsToBeBilled() == int_unitstobebilled && m_obj_OutCome.pbl_int_getUnitsToBeBilled() == flt_advanceunits)
				continue;
		}

		int errors[]=m_obj_OutCome.pbl_int_getError();
		int int_i=0;
		for (int_i=0; int_i<errors.length; int_i++)
			if (errors[int_i] == 0)
				break;
		if (int_i<errors.length)
		if (str_Cat.trim().equalsIgnoreCase("0"))
		{

		}

		for (int i=0; i<errors.length; i++)
		{
			if (i==0)
			{
				if (errors[i] != 0)
				{
					if(new TBL_MD_ERRORS().getErrorCriticality(new TBL_MD_ERRORS().getErrorID(errors[i]))==1)
						++int_serious_errors;
					else if (int_isoverlooked != 1)
						++int_warning_errors;
					if (errors[i] == 3549)
						break;
				}
				else break;
			}
			else if(errors[i] != 0)
			{
				if(new TBL_MD_ERRORS().getErrorCriticality(new TBL_MD_ERRORS().getErrorID(errors[i]))==1)
					++int_serious_errors;
				else
					++int_warning_errors;

				if (errors[i] == 3549)
					break;
			}
				else break;
		}



	}

	System.out.println("int_serious_errors"+ int_serious_errors);
	System.out.println("int_warning_errors"+ int_warning_errors);
	System.out.println("in last of reconcile");

	if(int_serious_errors>0)
		return 0;
	else if(int_warning_errors>0)
		return 1;
	else
		return 2;


}
////////////////////////////////////////////////////////

private int prv_int_reconcile(pbl_cls_CMDocument p_doc_userData)
{
	String str_query="";
	int int_prv_ms,int_prs_ms,int_prs_mr,int_prv_mr,int_m_range,int_advanceunits=-1,int_trf,umrmd_id=-1,int_custID,int_unitstobebilled, int_corrMonthUnits, int_setno;
	int int_doc_type=0, int_doc_id=0, int_customerstatus = 1,int_VOLTSPHASEWIRES=-1;
	double dbl_mf=0.0f;
	double dbl_prs_mr=-1,dbl_prv_mr=-1,dbl_advanceunits=-1;

	int int_serious_errors=0,int_warning_errors=0;
	int int_prv_resetno=-1,int_prs_resetno=-1,int_CUST_ISWAPDAEMPLOYEE=0;

	String str_Cat="";
	String str_table_name,str_table_id_name,str_doc_type;

	str_query = "SELECT DOC_DOCT_ID_REF, DOC_ID FROM TBL_DOC_INDEX WHERE DOC_ID = (SELECT DOC_ID FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+ m_int_recID +")";
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
        int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));

	}catch(Exception e)
	{
        System.out.println("***** Error in getting document type from prv_int_reconcile()");
        return -1;
	}


	if (int_doc_type == 4 )
	{
		str_table_name="mr_k_tab2";
		str_table_id_name = "mr_k_tab2_id";
	}
	else
	{
		str_table_name="mr_mdi_k_tab4";
		str_table_id_name = "mr_mdi_k_tab4_id";

	}
	System.out.println("befor while str_table_name = "+str_table_name);



	while (p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name))
	{
		if (str_table_name.trim().equalsIgnoreCase("mr_mdi_k_tab4"))
		{
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_CAT"))
				str_Cat=p_doc_userData.pbl_str_getData(str_table_name,"METER_CAT");
			else str_Cat = "";
			System.out.println("str_Cat = "+str_Cat);
			if (str_Cat.trim().equalsIgnoreCase("0"))
			{
				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PREV_RESETNO"))
					int_prv_resetno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"PREV_RESETNO"));
				else int_prv_resetno = -1;
				System.out.println("int_prv_resetno = "+int_prv_resetno);
				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "RESETNO"))
					int_prs_resetno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"RESETNO"));
				else int_prs_resetno = -1;
				System.out.println("int_prs_resetno = "+int_prs_resetno);
			}




		}

			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UMRMD_VOLTSPHASEWIRES"))
				int_VOLTSPHASEWIRES=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UMRMD_VOLTSPHASEWIRES"));
			else
				int_VOLTSPHASEWIRES = 0;
//

		int int_prvMonthUnits=0, int_CustomerStatus=0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRV_MONTH_UNITS"))
			int_prvMonthUnits=Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"PRV_MONTH_UNITS"));
		else int_prvMonthUnits = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS"))
			int_CustomerStatus=Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"CUST_STATUS"));
		else int_CustomerStatus = 0;

		//16062009
		//*******************
			if(int_CustomerStatus == 2 )
			continue;
		//********************


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CORRES_MONTH_UNITS"))
			int_corrMonthUnits=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"CORRES_MONTH_UNITS"));
		else int_corrMonthUnits = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_STATUS"))
			int_prs_ms=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"METER_STATUS"));
		else int_prs_ms = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_STATUS"))
			int_prv_ms=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"PRE_METER_STATUS"));
		else int_prv_ms = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_RANGE"))
			int_m_range=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"METER_RANGE"));
		else int_m_range = 0;


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_TOBE_BILLED"))
			int_unitstobebilled=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UNITS_TOBE_BILLED"));
		else int_unitstobebilled = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TARIF"))
			int_trf=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"TARIF"));
		else int_trf = 0;

		if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, str_table_id_name))
			umrmd_id=Integer.parseInt((String)p_doc_userData.pbl_str_getData_str(str_table_name,str_table_id_name));
		else umrmd_id = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUSTOMER_ID"))
			int_custID=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"CUSTOMER_ID"));
		else int_custID = -1;



		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_SEQ"))
			int_setno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"METER_SEQ"));
		else int_setno = -1;



		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "MF"))
			dbl_mf=Double.parseDouble((String)p_doc_userData.pbl_str_getData(str_table_name,"MF"));
		else dbl_mf = 1.0f;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS"))
			int_customerstatus=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"CUST_STATUS"));
		else int_customerstatus = 1;



		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_ISWAPDAEMPLOYEE"))
		int_CUST_ISWAPDAEMPLOYEE=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"CUST_ISWAPDAEMPLOYEE"));
		else int_CUST_ISWAPDAEMPLOYEE = 0;





		int int_category=1;
		try
		{
			int_category = Integer.parseInt(str_Cat.trim());
		}
		catch(Exception ex)
		{
		}

		if(int_category == 0)
			int_category = 3;

		cls_DissconnectedCustomer obj_DissconnectedCustomer = null;
		cls_ERODissconnectedCustomer obj_ERODissconnectedCustomer = null;

		if (int_customerstatus == -2)//Disconnected
		{

			obj_DissconnectedCustomer = new cls_DissconnectedCustomer(int_custID, int_setno, int_category, int_doc_id);
			if (!obj_DissconnectedCustomer.pbl_bln_isDCODataExist())
			{
				//3045//error
				str_query = "update "+str_table_name+" set EXCEPTIONS= '3045', ERR_DISC = 'Disconnected customer: Final MR not available' ";
				str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;

				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return -1;
				continue;
			}



			//123456
		}
		if (int_customerstatus == -3)//Disconnected Through ERO
		{
			obj_ERODissconnectedCustomer = new cls_ERODissconnectedCustomer(int_custID, int_setno, int_category, int_doc_id);
			if (!obj_ERODissconnectedCustomer.pbl_bln_isERODCODataExist())
			{
				//3046//error
				str_query = "update "+str_table_name+" set EXCEPTIONS= '3046', ERR_DISC = 'Disconnected customer through ERO: Final MR not available' ";
				str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;

				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return -1;
				continue;
			}
		}

//	}

	MRChecks obj_MRChecks =null;
	MDI_MRChecks obj_MDI_MRChecks =null;

	if (int_doc_type == 4)
	{
		if (int_customerstatus == -2)
		{
				int_unitstobebilled = obj_DissconnectedCustomer.pbl_int_getU2BB();
				int_prs_mr = (int) obj_DissconnectedCustomer.pbl_flt_getMR();
				int_advanceunits = (int) obj_DissconnectedCustomer.pbl_flt_getAdvanceUnits();
				int_prs_ms = (int) obj_DissconnectedCustomer.pbl_int_getMS();

				str_query = "update "+str_table_name+" set UNITS_ADVANCED = "+ int_advanceunits+" , EXCEPTIONS = '', UNITS_TOBE_BILLED = "+ int_unitstobebilled;
				str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;

				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return -1;

				continue;
		}
		else if (int_customerstatus == -3)
		{
				int_unitstobebilled = obj_ERODissconnectedCustomer.pbl_int_getU2BB();
				int_prs_mr = (int) obj_ERODissconnectedCustomer.pbl_flt_getMR();
				int_advanceunits = (int) obj_ERODissconnectedCustomer.pbl_flt_getAdvanceUnits();
				int_prs_ms = (int) obj_ERODissconnectedCustomer.pbl_int_getMS();

				str_query = "update "+str_table_name+" set PRES_MR= "+int_prs_mr+", UNITS_ADVANCED = "+ int_advanceunits+" ,  EXCEPTIONS = '', METER_STATUS = "+int_prs_ms+" ,UNITS_TOBE_BILLED = "+ int_unitstobebilled;
				str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;

				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return -1;
				continue;
		}
		else
		{
				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRES_MR"))
					int_prs_mr=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"PRES_MR"));
				else int_prs_mr = -1;
				System.out.println("int_prs_mr = "+int_prs_mr);

				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_ADVANCED"))
					int_advanceunits=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UNITS_ADVANCED"));
				else int_advanceunits = -1;
		}
		if(int_prv_ms == 4 && (int_prs_ms == 0 || int_prs_ms == 3))
		{
				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "LOCKTIMEREAD"))
					int_prv_mr=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"LOCKTIMEREAD"));
				else int_prv_mr = -1;
		}
		else
		{
				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_READING"))
					int_prv_mr=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"PRE_METER_READING"));
				else int_prv_mr = -1;
		}

		obj_MRChecks = new MRChecks(int_prv_ms,int_prs_ms,int_prs_mr,int_prv_mr,int_m_range,int_advanceunits,(float)dbl_mf,int_trf,int_custID,int_corrMonthUnits,int_setno, int_doc_id,int_prvMonthUnits,int_CustomerStatus,int_CUST_ISWAPDAEMPLOYEE);
	}
	else
	{

				if (int_customerstatus == -2)
				{
					System.out.println("********************* test1 *************");
					int_unitstobebilled = obj_DissconnectedCustomer.pbl_int_getU2BB();
					dbl_prs_mr = obj_DissconnectedCustomer.pbl_flt_getMR();
					dbl_advanceunits = obj_DissconnectedCustomer.pbl_flt_getAdvanceUnits();
					int_prs_ms = (int) obj_DissconnectedCustomer.pbl_int_getMS();
					//str_query = "update "+str_table_name+" set PRES_MR= "+dbl_prs_mr+", UNITS_ADVANCED = "+ dbl_advanceunits+" ,METER_STATUS = "+int_prs_ms+" ,UNITS_TOBE_BILLED = "+ int_unitstobebilled;
					str_query = "update "+str_table_name+" set PRES_MR= "+dbl_prs_mr+", UNITS_ADVANCED = "+ dbl_advanceunits+" ,UNITS_TOBE_BILLED = "+ int_unitstobebilled;
					str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;
					System.out.println("********************* test21 *************");
					p_doc_userData.prt_vid_setQuery(str_query);
					if(!p_doc_userData.pbl_bln_executeQuery())
						return -1;
					continue;
				}
				else if (int_customerstatus == -3)
				{
					int_unitstobebilled = obj_ERODissconnectedCustomer.pbl_int_getU2BB();
					dbl_prs_mr = obj_ERODissconnectedCustomer.pbl_flt_getMR();
					dbl_advanceunits = obj_ERODissconnectedCustomer.pbl_flt_getAdvanceUnits();
					int_prs_ms = (int) obj_ERODissconnectedCustomer.pbl_int_getMS();

					str_query = "update "+str_table_name+" set PRES_MR= "+dbl_prs_mr+", UNITS_ADVANCED = "+ dbl_advanceunits+" ,METER_STATUS = "+int_prs_ms+" ,UNITS_TOBE_BILLED = "+ int_unitstobebilled;
					str_query +=" where "+str_table_id_name+" = "+umrmd_id+ " AND MR_K_TAB1_ID = " + m_int_recID;;

					p_doc_userData.prt_vid_setQuery(str_query);
					if(!p_doc_userData.pbl_bln_executeQuery())
						return -1;
					continue;
				}
				else
				{

						if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRES_MR"))
							dbl_prs_mr=Double.parseDouble((String)p_doc_userData.pbl_str_getData(str_table_name,"PRES_MR"));
						else dbl_prs_mr = -1;




						if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_ADVANCED"))
									dbl_advanceunits=Double.parseDouble((String)p_doc_userData.pbl_str_getData(str_table_name,"UNITS_ADVANCED"));
						else dbl_advanceunits = -1;


				}


				if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRE_METER_READING"))
					dbl_prv_mr=Double.parseDouble((String)p_doc_userData.pbl_str_getData(str_table_name,"PRE_METER_READING"));
				else dbl_prv_mr = -1;


				System.out.println("######## PRES_MR = " + dbl_prs_mr);
				System.out.println("######## PRV_MR  = " + dbl_prv_mr);

				if (str_Cat.trim().equalsIgnoreCase("0"))
				{
					System.out.println("in mdi if-else obj_MRChecks");
					//,int_prv_resetno,int_prs_resetno,3

					obj_MDI_MRChecks = new MDI_MRChecks(int_prv_ms,int_prs_ms,dbl_prs_mr,dbl_prv_mr,int_m_range,dbl_advanceunits,dbl_mf,int_trf,int_custID,"3",int_prs_resetno,int_corrMonthUnits,int_setno, int_doc_id,int_VOLTSPHASEWIRES);
				}
				else
				{
					System.out.println("in mdi else obj_MRChecks");
					//,int_prv_resetno,int_prs_resetno,1
					obj_MDI_MRChecks = new MDI_MRChecks(dbl_prs_mr,int_prv_ms,int_prs_ms,dbl_prv_mr,int_m_range,dbl_advanceunits,dbl_mf,int_trf,int_custID,str_Cat,int_corrMonthUnits,int_setno, int_doc_id,int_VOLTSPHASEWIRES);
				}


		}

		cls_OutCome m_obj_OutCome;
		if (int_doc_type == 4)
		{
		 	m_obj_OutCome= obj_MRChecks.pbl_cls_OC_performMRChecks();


		}
		else
			m_obj_OutCome= obj_MDI_MRChecks.pbl_cls_OC_performMRChecks();
		System.out.println("Outcome\n"+m_obj_OutCome.toString());

		int errors[]=m_obj_OutCome.pbl_int_getError();
		int int_i=0;
		for (int_i=0; int_i<errors.length; int_i++)
			if (errors[int_i] == 0)
				break;
		if (int_i<errors.length)
		if (str_Cat.trim().equalsIgnoreCase("0"))
		{
//			if (int_prs_resetno == -1)
//				errors[int_i] =3543;
//			else if (int_prs_resetno < 0)
//				errors[int_i] =3544;
//			else if (int_prs_resetno < int_prv_resetno)
//				errors[int_i] =3542;
//			else if (int_prs_resetno == int_prv_resetno)
//				errors[int_i] =3546;
//			else if (int_prs_resetno > int_prv_resetno + 1)
//				errors[int_i] =3545;
		}


	String err_disc="";
	str_query = "update "+str_table_name+" set UNITS_TOBE_BILLED = "+m_obj_OutCome.pbl_int_getUnitsToBeBilled()+", EXCEPTIONS= '";

	for (int i=0; i<errors.length; i++)
			{
				if (i==0)
				{
					if (errors[i] != 0)
					{
						str_query += " " +errors[i];
						err_disc += " " + new TBL_MD_ERRORS().pbl_str_getErrorDescription(new TBL_MD_ERRORS().getErrorID(errors[i]));

						if(new TBL_MD_ERRORS().getErrorCriticality(new TBL_MD_ERRORS().getErrorID(errors[i]))==1)
							++int_serious_errors;
						else
							++int_warning_errors;
						if (errors[i] == 3549)
							break;
					}
					else break;
				}
				else if(errors[i] != 0)
				{

							str_query += " "+errors[i];
							err_disc += " " + new TBL_MD_ERRORS().pbl_str_getErrorDescription(new TBL_MD_ERRORS().getErrorID(errors[i]));

							if(new TBL_MD_ERRORS().getErrorCriticality(new TBL_MD_ERRORS().getErrorID(errors[i]))==1)
								++int_serious_errors;
							else
								++int_warning_errors;

							if (errors[i] == 3549)
							break;
				}
					else break;
			}
		str_query +="', ERR_DISC = '"+err_disc+"'  where "+str_table_id_name+" = "+umrmd_id + " AND MR_K_TAB1_ID = " + m_int_recID;

		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return -1;

	}


	if(str_table_name.equals("mr_mdi_k_tab4"))
	str_query="update mr_k_tab1 set (TOTAL_UNITS, TOTAL_KVARH, TOTAL_MDI, NO_OF_EXCEPTIONS, RECORDS_ENTERED)  = (select SUM(CASE WHEN METER_CAT =1 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN METER_CAT =2 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN METER_CAT =3 THEN NVL(UNITS_TOBE_BILLED,0) ELSE 0 END ),SUM(CASE WHEN NOT (exceptions is null) THEN 1 ELSE 0 END ),SUM(CASE WHEN NOT ( METER_STATUS is null and PRES_MR is null and  UNITS_ADVANCED is null) THEN 1 ELSE 0 END )  from "+str_table_name+" where mr_k_tab1_id = "+m_int_recID+" ) where MR_K_TAB1_ID = "+m_int_recID;
	else
	str_query="update mr_k_tab1 set (TOTAL_UNITS, TOTAL_KVARH, TOTAL_MDI, NO_OF_EXCEPTIONS, RECORDS_ENTERED) = (select sum(UNITS_TOBE_BILLED),0,0,SUM(CASE WHEN NOT (exceptions is null) THEN 1 ELSE 0 END ),SUM(CASE WHEN NOT ( METER_STATUS is null and PRES_MR is null and  UNITS_ADVANCED is null) THEN 1 ELSE 0 END )  from "+str_table_name+" where mr_k_tab1_id = "+m_int_recID+" ) where MR_K_TAB1_ID = "+m_int_recID;

	p_doc_userData.prt_vid_setQuery(str_query);
	if(!p_doc_userData.pbl_bln_executeQuery())
		return -1;
	System.out.println("int_serious_errors"+ int_serious_errors);
	System.out.println("int_warning_errors"+ int_warning_errors);
	System.out.println("in last of reconcile");




		if(int_serious_errors>0)
			return 0;
		else if(int_warning_errors>0)
				return 1;
			else
				return 2;




}
public boolean pbl_bln_reconcile(pbl_cls_CMDocument p_doc_userData)
{
	int int_resutl=prv_int_reconcile(p_doc_userData);
	if (int_resutl==-2)
	{
		System.out.println("\n*********** Transaction failure *********");
		return false;
	}
	else if (int_resutl==-1)
	{
		System.out.println("\n*********** No data to reconcile *********");
		return false;
	}

	else if (int_resutl==2)
	{
		System.out.println("\n*********** No Error All records are valid  *********");
		return true;
	}
	else if (int_resutl==1)
	{
		System.out.println("\n*********** No Serious Error All records are valid but check warning messages *********");
		return true;
	}
	else
	{
		System.out.println("\n*********** Serious Error(s) All records are not valid please reverify them *********");
		return false;
	}

}//end of pbl_vid_reconcile

public boolean pbl_bln_reconcile(pbl_cls_CMDocument p_doc_userData, int p_int_docID)
{
	int int_resutl=prv_int_reconcile(p_doc_userData,p_int_docID);
	if (int_resutl==-2)
	{
		System.out.println("\n*********** Transaction failure *********");
		return false;
	}
	else if (int_resutl==-1)
	{
		System.out.println("\n*********** No data to reconcile *********");
		return false;
	}

	else if (int_resutl==2)
	{
		System.out.println("\n*********** No Error All records are valid  *********");
		return true;
	}
	else if (int_resutl==1)
	{
		System.out.println("\n*********** No Serious Error All records are valid but check warning messages *********");
		return true;
	}
	else
	{
		System.out.println("\n*********** Serious Error(s) All records are not valid please reverify them *********");
		return false;
	}

}//end of pbl_vid_reconcile


public boolean pbl_bln_saveMRPreEnter(pbl_cls_CMDocument p_doc_userData, pbl_cls_CMDocument p_doc_prevDocument)
{

	int a = 1;
	if (a == 1)
	{
		System.out.println("{ ? = call FNC_SAVE_MR("+m_int_recID+") }");
		if(!p_doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_SAVE_MR("+m_int_recID+") }"))
		{
			System.out.println("MR not Saved Successfully");
			return false;
		}
		return true;
	}
	try
	{
	System.out.println("in start of pbl_vid_saveMRPreEnter()");
	System.out.println("in start of pbl_vid_saveMRPreEnter()");
	int int_doc_id, int_doc_status=0, int_doc_type=0, int_cust_status = 0;

	int_doc_id= prv_int_getDocumentID("mr_k_tab1");


	if (int_doc_id==-1)
	{
		System.out.println("Invalid document id in pbl_bln_saveMRPreEnter()");
		return false;
	}
	String str_query;

	str_query="select DOC_DOCS_ID_REF, DOC_DOCT_ID_REF from tbl_doc_index where doc_id = "+int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_status=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("Invalid document status in pbl_bln_saveMRPreEnter()");
		return false;
	}
	try
	{
		int_doc_type=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
	}
	catch(Exception e)
	{
		System.out.println("Invalid document type in pbl_bln_saveMRPreEnter()");
		return false;
	}

	if (!(int_doc_status==2 || int_doc_status==17 || int_doc_status==5 ||int_doc_status==7 ))
	{
		System.out.println("document already submitted/finalized  pbl_bln_saveMRPreEnter()");
		return false;
	}
	str_query="";

	int int_status,int_prsMR,int_unitAdvance,int_unitsToBeBilled,  //umrmd_id,
	int_resetno=-1;
	// convert from in to long integer by Najib 2018-02-22
	long umrmd_id  ;

	String str_table_name,str_record_id_name;
	//System.out.println("before if str_table_name = "+ str_table_name+",\t str_record_id_name = "+str_record_id_name);
	if (int_doc_type == 4)
	{
		str_table_name="mr_k_tab2";
		str_record_id_name ="mr_k_tab2_id";
	}
	else
	{
		str_table_name="mr_mdi_k_tab4";
		str_record_id_name ="mr_mdi_k_tab4_id";
	}

	//System.out.println("after if str_table_name = "+ str_table_name+",\t str_record_id_name = "+str_record_id_name);
	if (! p_doc_userData.pbl_bln_StartTransaction())
	{
		System.out.println("Transaction not started.------>pbl_bln_saveMRPreEnter()");
		return false;
	}

	str_query = "delete from tbl_mrerrors where umre_umrmd_id_ref  in ((SELECT  "+str_record_id_name+" FROM  "+str_table_name+"  WHERE  mr_k_tab1_id = "+ m_int_recID+" ))";

	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
	}

	while (p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name))
	{


		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_STATUS"))
			int_status=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"METER_STATUS"));
		else int_status = -1;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUST_STATUS"))
			int_cust_status=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"CUST_STATUS"));
		else int_cust_status = -1;

//		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "PRES_MR"))
//			int_prsMR=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"PRES_MR"));
//		else int_prsMR = -1;
//
//		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_ADVANCED"))
//			int_unitAdvance=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UNITS_ADVANCED"));
//		else int_unitAdvance = -1;
//
		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "UNITS_TOBE_BILLED"))
			int_unitsToBeBilled=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"UNITS_TOBE_BILLED"));
		else int_unitsToBeBilled = -1;



		if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, str_record_id_name))
			umrmd_id=Long.parseLong((String)p_doc_userData.pbl_str_getData_str(str_table_name,str_record_id_name));
		else umrmd_id = -1;



//		System.out.println("int_status = "+ int_status);
//		System.out.println("int_prsMR = "+ int_prsMR);
//		System.out.println("int_unitAdvance = "+ int_unitAdvance);
//		System.out.println("int_unitsToBeBilled = "+ int_unitsToBeBilled);

		if (str_table_name.equalsIgnoreCase("mr_mdi_k_tab4"))
		{
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "RESETNO"))
				int_resetno=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"RESETNO"));
			else int_resetno = -1;
		}
		System.out.println("int_resetno = "+ int_resetno);
		str_query = "update tbl_mrmeterdetail set ";

		//if(int_prsMR != -1)
		System.out.println("**&&&^^ isoverlook = "+ p_doc_userData.pbl_str_getData(str_table_name,"ISOVERLOOKED"));
		str_query += " UMRMD_ISOVERLOOKED = "+ (p_doc_userData.pbl_str_getData(str_table_name,"ISOVERLOOKED").equalsIgnoreCase("Y") ? 1 : 0) +" , UMRMD_PRESENTREADING = " + p_doc_userData.pbl_str_getData(str_table_name,"PRES_MR")+" , ";
		//else
		//	str_query += "UMRMD_PRESENTREADING = '',"  ;
		if(int_status != -1 && int_status !=0)
			str_query += "UMRMD_METERSTATUS = " + int_status + " , ";
		else
			str_query += "UMRMD_METERSTATUS = 0 , " ;
		//if(int_unitAdvance != -1)
		str_query += "UMRMD_UNITSADVANCED = " + p_doc_userData.pbl_str_getData(str_table_name,"UNITS_ADVANCED")+" , ";
		//else
		//	str_query += "UMRMD_UNITSADVANCED = '' , " ;
		if(int_unitsToBeBilled != -1)
			str_query += "UMRMD_UNITSTOBEBILLED = " + int_unitsToBeBilled + " ";
		else
			str_query += "UMRMD_UNITSTOBEBILLED = ''  ";
		if (str_table_name.equalsIgnoreCase("mr_mdi_k_tab4"))
		{
			if(int_resetno != -1)
				str_query += ", UMRMD_RESETNO = " + int_resetno + " ";
			else
				str_query += ", UMRMD_RESETNO = ''  ";
		}
		str_query += " where umrmd_id = " + umrmd_id;

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

//		str_query = "delete from tbl_mrerrors where umre_umrmd_id_ref = "+umrmd_id;
//
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}

		StringTokenizer strtkz_st = new StringTokenizer("");
		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "EXCEPTIONS"))
				strtkz_st = new StringTokenizer(p_doc_userData.pbl_str_getData(str_table_name,"EXCEPTIONS"),",");
		else
			strtkz_st = new StringTokenizer("");

	     while (strtkz_st.hasMoreTokens())
		 {
		 	String str_errCode = strtkz_st.nextToken();
		 	str_errCode = str_errCode.trim();
			if (str_errCode.equals("3041") || str_errCode.equals("3042") )
			{
				str_query = "update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = " + (str_errCode.equals("3042") ? 2 : (str_errCode.equals("3041")) ? 8 : 0 );
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}

			if (int_status == 6 )
			{
				str_query  = "update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = 1 ";
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}

			if (int_status == 1 || int_status == 2 )
			{
				str_query =  " update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = 3 ";
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}
			if (int_status == 9 || (int_cust_status == -2 || int_cust_status == -3))
			{
				str_query =  " update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = 4 ";
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}

			if (int_status == 4 )
			{
				str_query =  " update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = 5 ";
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}

			if (int_cust_status == 0 || int_cust_status == 3 )
			{
				str_query =  " update tbl_mrmeterdetail set UMRMD_CONSUMPTIONCODE = 6 ";
				str_query += " where umrmd_id = " + umrmd_id;

				if (! prv_bln_addTransaction(p_doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}

			}

			//	new TBL_MD_ERRORS().getErrorID(Integer.parseInt(str_errCode.trim()))

		 	str_query = " insert into tbl_mrerrors (UMRE_UMRMD_ID_REF,UMRE_ERR_ID_REF,UMRE_ERR_DISCRIPTION) values(" + umrmd_id + "," + str_errCode +",'"+new TBL_MD_ERRORS().pbl_str_getErrorDescription(new TBL_MD_ERRORS().getErrorID(Integer.parseInt(str_errCode.trim())))+"' )";

			System.out.println("*=*=*=*=*=*=*=*=*=*=*=*=*=*******===== "+ str_query);

		 	if (! prv_bln_addTransaction(p_doc_userData, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
				return false;
			}

	     }
	}

	str_query="select DOC_DOCS_ID_REF from  tbl_doc_index ";
	str_query+="where doc_id = "+int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{

		int_doc_status=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));

	}
	catch(Exception e)
	{
		System.out.println("pbl_bln_save() invalid doc_id");

			System.out.println("Unsuccessfull\t"+	str_query);
			if(p_doc_userData.pbl_bln_RollbackTransaction())
			{
				System.out.println("RollbackTransaction");
				return false;
			}
			else
			{
				System.out.println("RollbackTransaction failure");
				return false;
			}



	}
	if(!(p_doc_userData.pbl_bln_isNextRowAvailable("mr_k_tab1")))
	{
		System.out.println("Invalid data in mr_k_tab1  pbl_vid_saveMRPreEnter()");
		return false;
	}


	//System.out.println("+++++__________="+p_doc_userData.pbl_bln_isNextRowAvailable("mr_k_tab1"));
	str_query = "update tbl_mrmaster ";
	if (p_doc_userData.pbl_bln_isColAvailable("mr_k_tab1", "RECORDS_ENTERED"))
		str_query+= " set UMRM_MRRECORDSENTERED = "+Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_k_tab1","RECORDS_ENTERED")) + " , ";
	else
		str_query+= " set UMRM_MRRECORDSENTERED = 0 , ";
	if (p_doc_userData.pbl_bln_isColAvailable("mr_k_tab1", "NO_OF_EXCEPTIONS"))
		str_query+= "  UMRM_NOOFEXCEPTIONS = "+Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_k_tab1","NO_OF_EXCEPTIONS")) + " , ";
	else
		str_query+= "  UMRM_NOOFEXCEPTIONS = 0 , ";

	if (p_doc_userData.pbl_bln_isColAvailable("mr_k_tab1", "TOTAL_KVARH"))
		str_query+= "  UMRM_TOTALKVARH = "+Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_k_tab1","TOTAL_KVARH")) + " , ";
	else
		str_query+= "  UMRM_TOTALKVARH = 0 , ";

	if (p_doc_userData.pbl_bln_isColAvailable("mr_k_tab1", "TOTAL_MDI"))
		str_query+= "  UMRM_TOTALMDI = "+Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_k_tab1","TOTAL_MDI")) + " , ";
	else
		str_query+= "  UMRM_TOTALMDI = 0 , ";

	if (p_doc_userData.pbl_bln_isColAvailable("mr_k_tab1", "TOTAL_UNITS"))
		str_query+= "  UMRM_TOTALUNITS = "+Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_k_tab1","TOTAL_UNITS")) + "  ";
	else
		str_query+= "  UMRM_TOTALUNITS = 0  ";

	str_query+= " where umrm_doc_id_ref = "+ int_doc_id + " and umrm_version = (select doc_currentversion from tbl_doc_index where doc_id = "+ int_doc_id + " )";

	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	if (int_doc_status!=2)
	{
		str_query= " update tbl_doc_index set DOC_DOCS_ID_REF = 2 where DOC_ID = "+ int_doc_id;

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
		str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",0,'MR Under Process',2,2)";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

	}



	if(p_doc_userData.pbl_bln_CommitTransaction())
	{
		System.out.println("CommitTransaction");
		return true;
	}
	else if(p_doc_userData.pbl_bln_RollbackTransaction())
	{
		System.out.println("RollbackTransaction");
		return false;
	}
	else
	{
		System.out.println("RollbackTransaction failure");
		return false;
	}
	}catch(Exception e)
	{
		e.printStackTrace();
		return false;
	}

}//end of pbl_vid_saveMRPreEnter


public boolean pbl_bln_canSubmitMRPreEnter(pbl_cls_CMDocument p_doc_userData)
{
	System.out.println("in start of pbl_bln_canSubmitMRPreEnter()");
	int int_doc_id, int_doc_status=0, int_doc_type=0;

	int_doc_id= prv_int_getDocumentID("mr_k_tab1");
	if (int_doc_id==-1)
	{
		System.out.println("Invalid document id in pbl_bln_saveMRPreEnter()");
		return false;
	}
	String str_query;

	str_query="select DOC_DOCS_ID_REF, DOC_DOCT_ID_REF from tbl_doc_index where doc_id = "+int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_status=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("Invalid document status in pbl_bln_saveMRPreEnter()");
		return false;
	}
	try
	{
		int_doc_type=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
	}
	catch(Exception e)
	{
		System.out.println("Invalid document type in pbl_bln_saveMRPreEnter()");
		return false;
	}

	if (!(int_doc_status==2 || int_doc_status==17 || int_doc_status==5 ||int_doc_status==7 ))
	{
		System.out.println("document already submitted/finalized  pbl_bln_canSubmitMRPreEnter()");
		return false;
	}
	str_query="";

	int int_CustomerID=0,int_setNo=0, int_isOverLooked=0;

	String str_table_name,str_record_id_name, str_Type = "KWH" ;

	if (int_doc_type == 4)
	{
		str_table_name="mr_k_tab2";
		str_record_id_name ="mr_k_tab2_id";
	}
	else
	{
		str_table_name="mr_mdi_k_tab4";
		str_record_id_name ="mr_mdi_k_tab4_id";
	}

	while (p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name))
	{

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "ISOVERLOOKED"))
			int_isOverLooked = (p_doc_userData.pbl_str_getData(str_table_name,"ISOVERLOOKED").equalsIgnoreCase("Y") ? 1 : 0 );
		else
			int_isOverLooked = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "CUSTOMER_ID"))
			int_CustomerID = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"CUSTOMER_ID"));
		else
			int_CustomerID = 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_SEQ"))
			int_setNo = Integer.parseInt(p_doc_userData.pbl_str_getData(str_table_name,"METER_SEQ"));
		else
			int_setNo = 0;

		if (str_table_name.equalsIgnoreCase("mr_mdi_k_tab4"))
		{
			if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "METER_CAT"))
				str_Type = p_doc_userData.pbl_str_getData(str_table_name,"METER_CAT");
			else
				str_Type = "KWH";
		}


		StringTokenizer strtkz_Errors = new StringTokenizer("");
		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "EXCEPTIONS"))
				strtkz_Errors = new StringTokenizer(p_doc_userData.pbl_str_getData(str_table_name,"EXCEPTIONS"));
		else
			strtkz_Errors = new StringTokenizer("");

		TBL_MD_ERRORS obj_MRErrors = new TBL_MD_ERRORS();
	     while (strtkz_Errors.hasMoreTokens())
		 {
		 	int int_ErrorCode = Integer.parseInt(strtkz_Errors.nextToken());
//			ADialog.error(1,null,"Error Code = "+int_ErrorCode);
//			ADialog.error(1,null,"Error/Exp = "+obj_MRErrors.getErrorCriticality(int_ErrorCode));


			if (int_isOverLooked == 0 && obj_MRErrors.getErrorCriticality(int_ErrorCode) != 2)
			{
				System.out.println("******* Record not overlooked which contain error/exception");
				//ADialog.error(1,null,"Error not Overlooked for:\nCustomerID = "+int_CustomerID+"\nSet No. = "+int_setNo+"\nMeter Type = "+str_Type+"");
				m_ErrorString="Error not Overlooked for:\nCustomerID = "+int_CustomerID+"\nSet No. = "+int_setNo+"\nMeter Type = "+str_Type+"";
				return false;
			}

		 	if (obj_MRErrors.getErrorCriticality(int_ErrorCode) == 1)
			{
				//ADialog.error(1,null,"Error in record:\nCustomerID = "+int_CustomerID+"\nSet No. = "+int_setNo+"\nMeter Type = "+str_Type+"");
				m_ErrorString="Error in record:\nCustomerID = "+int_CustomerID+"\nSet No. = "+int_setNo+"\nMeter Type = "+str_Type+"";
				return false;
			}


		 }
	}

	return true;
}//end of pbl_bln_canSubmitMRPreEnter

private int prv_int_getDocumentID(String p_str_tableName)
{
	pbl_cls_CMDocument doc_userData = new pbl_cls_CMDocument();
	int int_doc_id=-1;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query;
	str_query = "Select DOC_ID from " + p_str_tableName +" where "+p_str_tableName+"_id = "+m_int_recID;

	doc_userData.prt_vid_setQuery(str_query);

	try
	{
		int_doc_id = Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));

	}
	catch(Exception e)
	{
		System.out.println("prv_int_getDocumentID()----> Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
		return -1;
	}

	return int_doc_id;
}

private int prv_int_getDocumentID (String p_str_tableName,String p_str_colName, int p_int_recordID)
{
	pbl_cls_CMDocument doc_userData = new pbl_cls_CMDocument();
	int int_doc_id;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query="";
	if (p_str_colName.equalsIgnoreCase("mr_pe_id"))
	{
		//str_query = "Select   BATCHNO,  SUBDIV, TYPE from " + p_str_tableName +" where "+p_str_colName+" =  "+p_int_recordID+"";
		str_query = "Select   DOC_ID from " + p_str_tableName +" where "+p_str_colName+" =  "+p_int_recordID+"";
	}


	System.out.println("in doucument **********************************************\n"+str_query);

	System.out.println("str_query = "+ str_query);
	doc_userData.prt_vid_setQuery(str_query);

	try
	{

		int_doc_id = Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));
		System.out.println("docID after casting ");

	}
	catch(Exception e)
	{
		System.out.println("prv_int_getDocumentID()----> Document id of current month not exist");
		return -1;
	}
	System.out.println("docID returning = "+int_doc_id);
	return int_doc_id;
}


public String pbl_str_submitMRPreEnter(pbl_cls_CMDocument p_doc_userData, pbl_cls_CMDocument p_doc_prevDocument)
{
	int int_doc_id, int_doc_status, int_doc_type_id;
	int_doc_id= prv_int_getDocumentID("mr_k_tab1");
	if (int_doc_id==-1)
	{
		System.out.println("Invalid document id in pbl_vid_submitMRPreEnter()");
		return "RtnError: Invalid Document ID in Submitting MR";
	}
	String str_query;
	str_query="select DOC_DOCS_ID_REF,DOC_DOCT_ID_REF from tbl_doc_index where doc_id = "+int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_status  = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		int_doc_type_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
	}
	catch(Exception e)
	{
		System.out.println("Invalid document status in pbl_vid_submitMRPreEnter()");
		return "RtnError: Invalid Document Status in Submitting MR";
	}

	if (int_doc_status==3 || int_doc_status==6)
	{
		System.out.println("document already submitted/finalized  pbl_vid_submitMRPreEnter()");
		return "RtnError: Document Already Submitted/Finalized";
	}

	pbl_cls_CMDocument doc_userData = p_doc_userData;

//	String str_arr_names[]=new String[3];	02-10-2009
//	str_arr_names[0]="mr_k_tab2";			02-10-2009
//	str_arr_names[1]="mr_mdi_k_tab4";		02-10-2009
//	str_arr_names[2]="mr_k_tab1";			02-10-2009

	pbl_cls_CMDocument obj_Document = new pbl_cls_CMDocument();
/*
	int int_resutl=prv_int_reconcile(doc_userData);
	if (int_resutl==-2)
	{
		System.out.println("\n*********** Transaction failure *********");
		return false;
	}
	else if (int_resutl==-1)
	{
		System.out.println("\n*********** No data to reconcile *********");
		return false;
	}

	else if (int_resutl==2)
		System.out.println("\n*********** No Error All records are valid  *********");
	else if (int_resutl==1)
	{
			System.out.println("\n*********** No Serious Error All records are valid but check warning messages *********");
			obj_Document = new pbl_cls_CMDocument();
			obj_Document.pbl_bln_addNewTable("mr_k_tab1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+ m_int_recID);
			obj_Document.pbl_bln_addNewTable("mr_k_tab2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = "+ m_int_recID);
			obj_Document.pbl_bln_addNewTable("mr_mdi_k_tab4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = "+ m_int_recID);

			if (! pbl_bln_canSubmitMRPreEnter(obj_Document))
			{
				obj_Document.pbl_vid_removeTable("mr_k_tab1");
				obj_Document.pbl_vid_removeTable("mr_k_tab2");
				obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");
			 	return false;
			}
				obj_Document.pbl_vid_removeTable("mr_k_tab1");
				obj_Document.pbl_vid_removeTable("mr_k_tab2");
				obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");

	}
	else
	{
			System.out.println("\n*********** Serious Error(s) All records are not valid please reverify them *********");
			obj_Document = new pbl_cls_CMDocument();
			obj_Document.pbl_bln_addNewTable("mr_k_tab1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+ m_int_recID);
			obj_Document.pbl_bln_addNewTable("mr_k_tab2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = "+ m_int_recID);
			obj_Document.pbl_bln_addNewTable("mr_mdi_k_tab4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = "+ m_int_recID);

			if (! pbl_bln_canSubmitMRPreEnter(obj_Document))
			{
				obj_Document.pbl_vid_removeTable("mr_k_tab1");
				obj_Document.pbl_vid_removeTable("mr_k_tab2");
				obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");

			 	return false;
			}

				obj_Document.pbl_vid_removeTable("mr_k_tab1");
				obj_Document.pbl_vid_removeTable("mr_k_tab2");
				obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");

		}

*/
/////////////////////////////////////////////////////////////
		if (int_doc_type_id == 4)
		{

			System.out.println("{ ? = call FNC_RECONCILE_MR ("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }");
			String str_return = obj_Document.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_RECONCILE_MR("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }");
			if(!str_return.equals("1"))
			{
				System.out.println("MR not Reconcile");
				return "RtnError: Reconcilation Failure\n"+str_return;
			}

//			System.out.println("{ ? = call FNC_RECONCILE_MR("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }");
//			if(!obj_Document.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }"))
//			{
//				System.out.println("MR not Reconcile successfully");
//				return "RtnError: Reconciliation Error in Submitting MR";
//			}
		}
		else
		{
			System.out.println("{ ? = call FNC_RECONCILE_MR_MDI ("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }");
			if(!obj_Document.pbl_bln_StartTransaction_CS("{ ? = call FNC_RECONCILE_MR_MDI("+m_int_recID+","+int_doc_id+","+int_doc_type_id+") }"))
			{
				System.out.println("MR not Reconcile successfully");
				return "RtnError: Reconciliation Error in Submitting MR";
			}
		}
		str_query = "SELECT COUNT(*) FROM "+ (int_doc_type_id == 4 ? "MR_K_TAB2" : "MR_MDI_K_TAB4") +" WHERE ERR_CRITICALITY = 1 AND MR_K_TAB1_ID = "+ m_int_recID;
		obj_Document.prt_vid_setQuery(str_query);
		try
		{
			if(Integer.parseInt(obj_Document.pbl_bln_executeQuery(1)) > 0)
			{
				System.out.println("There are some Critical Errors so please resolve these errors before submission!");
				str_query = "SELECT MIN(CUSTOMER_ID) FROM "+ (int_doc_type_id == 4 ? "MR_K_TAB2" : "MR_MDI_K_TAB4") +" WHERE ERR_CRITICALITY = 1 AND MR_K_TAB1_ID = "+ m_int_recID;
				obj_Document.prt_vid_setQuery(str_query);
				return "RtnError: Critical Error Customer ID = "+obj_Document.pbl_bln_executeQuery(1);
			}
		}
		catch(Exception ex){System.out.println("Error in query : "+str_query); return "RtnError: Reconciliation Error in Submitting MR";}

		str_query = "SELECT COUNT(*) FROM "+ (int_doc_type_id == 4 ? "MR_K_TAB2" : "MR_MDI_K_TAB4") +" WHERE EXCEPTIONS IS NOT NULL AND ISOVERLOOKED = 'N' AND MR_K_TAB1_ID = "+ m_int_recID;
			obj_Document.prt_vid_setQuery(str_query);
			try
			{
				if(Integer.parseInt(obj_Document.pbl_bln_executeQuery(1)) > 0)
				{
					System.out.println("Some Errors are not checked. Please Check them bebore submission");
					str_query = "SELECT MIN(CUSTOMER_ID) FROM "+ (int_doc_type_id == 4 ? "MR_K_TAB2" : "MR_MDI_K_TAB4") +" WHERE EXCEPTIONS IS NOT NULL AND ISOVERLOOKED = 'N' AND MR_K_TAB1_ID = "+ m_int_recID;
					obj_Document.prt_vid_setQuery(str_query);
					return "RtnError: Errors not checked for Customer ID = "+obj_Document.pbl_bln_executeQuery(1);
				}
			}
			catch(Exception ex){System.out.println("Error in query : "+str_query); return "RtnError: Reconciliation Error in Submitting MR";}


////////////////////////////////////////////////////////////

	obj_Document = new pbl_cls_CMDocument();

	obj_Document.pbl_bln_addNewTable("mr_k_tab1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+ m_int_recID);
	obj_Document.pbl_bln_addNewTable("mr_k_tab2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = "+ m_int_recID);
	obj_Document.pbl_bln_addNewTable("mr_mdi_k_tab4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = "+ m_int_recID);

	if (! pbl_bln_saveMRPreEnter(obj_Document, p_doc_prevDocument))
	{
		obj_Document.pbl_vid_removeTable("mr_k_tab1");
		obj_Document.pbl_vid_removeTable("mr_k_tab2");
		obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");
		return "RtnError: Save Error in Submitting MR";
	}

	obj_Document.pbl_vid_removeTable("mr_k_tab1");
	obj_Document.pbl_vid_removeTable("mr_k_tab2");
	obj_Document.pbl_vid_removeTable("mr_mdi_k_tab4");

	obj_Document = new pbl_cls_CMDocument();

	obj_Document.pbl_bln_addNewTable("mr_k_tab1","SELECT * FROM MR_K_TAB1 WHERE MR_K_TAB1_ID = "+ m_int_recID);
	//obj_Document.pbl_bln_addNewTable("mr_k_tab2","SELECT * FROM MR_K_TAB2 WHERE MR_K_TAB1_ID = "+ m_int_recID);
	//obj_Document.pbl_bln_addNewTable("mr_mdi_k_tab4","SELECT * FROM MR_MDI_K_TAB4 WHERE MR_K_TAB1_ID = "+ m_int_recID);


	if (! prv_bln_updateMRDetail(obj_Document))
	{
		obj_Document.pbl_vid_removeTable("mr_k_tab1");
		return "RtnError: Updation MRDetail Error in Submitting MR";
	}
	else
	{
		obj_Document.pbl_vid_removeTable("mr_k_tab1");
		return "MR Submitted Successfully";
	}


}//end of pbl_vid_submitMRPreEnter

private boolean prv_bln_updateMRDetail(pbl_cls_CMDocument p_doc_userData)
{
	int int_doc_id, int_doc_type=0;
	int_doc_id= prv_int_getDocumentID("mr_k_tab1");
	if (int_doc_id==-1)
	{
		System.out.println("Invalid document id in prv_bln_updateMRDetail()");
		return false;
	}

	int  int_setno;
	long umrmd_id , int_umrmd_umrd_id_ref = 0l ;
	String str_query;
	String str_table_name,str_table_id_name,str_doc_type;

	str_query = "select doc_doct_id_ref from tbl_doc_index where doc_id = "+ int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("***** Invalid Document Type ");
		return false;
	}


	if (int_doc_type == 4 )
	{
		str_table_name="mr_k_tab21";
		str_table_id_name = "mr_k_tab2_id";
	}
	else
	{
		str_table_name="mr_mdi_k_tab41";
		str_table_id_name = "mr_mdi_k_tab4_id";

	}

	if (! p_doc_userData.pbl_bln_StartTransaction())
	{
			System.out.println("Transaction not started.------>prv_bln_updateMRDetail()");
			return false;
	}
	String str_newtable = "";
	if (int_doc_type == 4 )
	{
		str_newtable =" SELECT UMRD_ID,UMRD_CUST_ID_REF, "
			+" SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED END) TOT_KWH_UNITS, "
			+" SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED END) TOT_KVARH_UNITS, "
			+" MAX(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_UNITSTOBEBILLED END) TOT_MDI_UNITS "
			+" FROM TBL_MRDETAIL   "
			+" INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION "
			+" WHERE UMRD_DOC_ID_REF = "+int_doc_id
			+" GROUP BY UMRD_ID,UMRD_CUST_ID_REF  ";

	}
	else
	{
		str_newtable = " SELECT 	UMRD_ID,UMRD_CUST_ID_REF, \n"
			+" SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_KWH_UNITS, \n"
			+" SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_KVARH_UNITS, \n"
			+" MAX(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_UNITSTOBEBILLED ELSE 0 END) TOT_MDI_UNITS \n"
//			+" MAX (ROUND(CASE WHEN TRF_CODE = 28 AND UMRMD_METERCATEGORY = 3 THEN (CASE WHEN UMRMD_METERSTATUS <> 4 THEN GREATEST(UMRMD_UNITSADVANCED * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END), (CASE WHEN UMRMD_RESETNO > 0 AND UMRMD_PREVIOUS_RESETNO > 0 AND UMRMD_RESETNO - UMRMD_PREVIOUS_RESETNO = 1 AND UMRMD_PRESENTREADING > 0 AND (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 AND UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 THEN (UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END)) * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END) ELSE 0 END)) ELSE UMRMD_UNITSTOBEBILLED END) ELSE 0 END)) + \n"
//			+" NVL(ROUND(SUM(CASE WHEN TRF_CODE <> 28 AND TRF_NOOFTIMESLICES > 1 THEN NVL(CASE WHEN UMRMD_SETNO = 1 AND UMRMD_METERCATEGORY = 3 THEN (CASE WHEN UMRMD_METERSTATUS <> 4 THEN GREATEST(UMRMD_UNITSADVANCED * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END), (CASE WHEN UMRMD_RESETNO > 0 AND UMRMD_PREVIOUS_RESETNO > 0 AND UMRMD_RESETNO - UMRMD_PREVIOUS_RESETNO = 1 AND UMRMD_PRESENTREADING > 0 AND (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 AND UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 THEN (UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END)) * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END) ELSE 0 END)) ELSE UMRMD_UNITSTOBEBILLED END) ELSE 0 END,0) \n"
//			+"    ELSE CASE WHEN TRF_CODE <> 28 AND UMRMD_METERCATEGORY = 3 THEN (CASE WHEN UMRMD_METERSTATUS <> 4 THEN GREATEST(UMRMD_UNITSADVANCED * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END), (CASE WHEN UMRMD_RESETNO > 0 AND UMRMD_PREVIOUS_RESETNO > 0 AND UMRMD_RESETNO - UMRMD_PREVIOUS_RESETNO = 1 AND UMRMD_PRESENTREADING > 0  AND (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 AND UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 THEN (UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END)) * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END) ELSE 0 END)) ELSE UMRMD_UNITSTOBEBILLED END) ELSE 0 END END \n"
//			+"    * (CASE WHEN TRF_NOOFTIMESLICES > 1 AND TRF_CODE IN (47,53) THEN 4/24 \n"
//			+"    		   WHEN TRF_NOOFTIMESLICES > 1 AND TRF_CODE NOT IN (47,53) THEN 20/24 ELSE 1 END) \n"
//			+" )),0) + \n"
//			+" NVL(ROUND(SUM(CASE WHEN TRF_NOOFTIMESLICES > 1 THEN NVL(CASE WHEN UMRMD_SETNO = 2 AND UMRMD_METERCATEGORY = 3 THEN (CASE WHEN UMRMD_METERSTATUS <> 4 THEN GREATEST(UMRMD_UNITSADVANCED * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END), (CASE WHEN UMRMD_RESETNO > 0 AND UMRMD_PREVIOUS_RESETNO > 0 AND UMRMD_RESETNO - UMRMD_PREVIOUS_RESETNO = 1 AND UMRMD_PRESENTREADING > 0 AND (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 AND UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 THEN (UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END)) * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END) ELSE 0 END)) ELSE UMRMD_UNITSTOBEBILLED END) ELSE 0 END,0) \n"
//			+" 	 ELSE 0 END		 \n"
//			+" * (CASE WHEN TRF_NOOFTIMESLICES > 1 AND TRF_CODE IN (47,53) THEN 8/24 \n"
//			+"    		   WHEN TRF_NOOFTIMESLICES > 1 AND TRF_CODE NOT IN (47,53) THEN 4/24 ELSE 1 END) \n"
//			+" )),0) + \n"
//			+" NVL(ROUND(SUM(CASE WHEN TRF_NOOFTIMESLICES > 1 THEN NVL(CASE WHEN UMRMD_SETNO = 3 AND UMRMD_METERCATEGORY = 3 THEN (CASE WHEN UMRMD_METERSTATUS <> 4 THEN GREATEST(UMRMD_UNITSADVANCED * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END), (CASE WHEN UMRMD_RESETNO > 0 AND UMRMD_PREVIOUS_RESETNO > 0 AND UMRMD_RESETNO - UMRMD_PREVIOUS_RESETNO = 1 AND UMRMD_PRESENTREADING > 0 AND (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 AND UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END) > 0 THEN (UMRMD_PRESENTREADING - (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_INITIALREADING ELSE UMRMD_PREVIOUSREADING END)) * (CASE WHEN UMRMD_METERSTATUS = 6 THEN UMCO_MULTIPLYINGFACTOR ELSE UMRMD_MULTIPLYINGFACTOR END) ELSE 0 END)) ELSE UMRMD_UNITSTOBEBILLED END) ELSE 0 END,0) \n"
//			+" 	 ELSE 0 END		 \n"
//			+" * (CASE WHEN TRF_NOOFTIMESLICES > 1 AND TRF_CODE IN (47,53) THEN 12/24 \n"
//			+" 	ELSE 1 END) \n"
//			+" )),0) TOT_MDI_UNITS \n"
			+" FROM TBL_MRDETAIL \n"
			+" INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION \n"
			+" INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID \n"
			+" INNER JOIN TBL_MD_TARIFFS ON TRF_ID = UMRD_TRF_ID_REF \n"
			//+" LEFT OUTER JOIN VU_MCO ON UMCO_CUST_ID_REF = UMRD_CUST_ID_REF \n"
			//+" 	AND UMCO_BILLCYC_ID_REF = DOC_BILLCYC_ID_REF  \n"
			//+" 	AND UMCO_SETNO = UMRMD_SETNO  \n"
			//+" 	AND UMCO_METERCATEGORY = UMRMD_METERCATEGORY \n"
			//+"  AND DOC_DOCT_ID_REF <> 4 \n"
			+" WHERE UMRD_DOC_ID_REF = "+ int_doc_id +" \n"
			+" GROUP BY UMRD_ID,UMRD_CUST_ID_REF";

	}

//						" SELECT UMRD_ID, "
//						+" SUM(CASE WHEN UMRMD_METERCATEGORY = 1 THEN UMRMD_UNITSTOBEBILLED END) TOT_KWH_UNITS, "
//						+" SUM(CASE WHEN UMRMD_METERCATEGORY = 2 THEN UMRMD_UNITSTOBEBILLED END) TOT_KVARH_UNITS, "
//						+" SUM(CASE WHEN UMRMD_METERCATEGORY = 3 THEN UMRMD_UNITSTOBEBILLED END) TOT_MDI_UNITS "
//						+" FROM TBL_MRDETAIL   "
//						+" INNER JOIN TBL_MRMETERDETAIL ON UMRMD_UMRD_ID_REF = UMRD_ID  INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION "
//						+" WHERE UMRD_DOC_ID_REF = "+int_doc_id
//						+" GROUP BY UMRD_ID  ";
//
						//	"SELECT UMRD_ID,sum ( UMRMD_UNITSTOBEBILLED ) UNITSTOBEBILLED  "
						//	+" FROM tbl_mrdetail  "
						//	+" inner join tbl_mrmeterdetail on UMRMD_UMRD_ID_REF = UMRD_ID  INNER JOIN TBL_DOC_INDEX ON UMRD_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UMRD_VERSION "
						//	+" WHERE UMRMD_METERCATEGORY = 1 "
						//	+" AND umrd_doc_id_ref = "+int_doc_id
						//	+" GROUP by UMRD_ID ";

	p_doc_userData.pbl_bln_addNewTable(str_table_name,str_newtable);
	while (p_doc_userData.pbl_bln_isNextRowAvailable(str_table_name))
	{
		int int_UNITSTOBEBILLED,int_tot_kvarh_units; //,int_tot_mdi_units;
		long int_umrdID = 0l;
		double dbl_mdi_units;
		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_KWH_UNITS"))
			int_UNITSTOBEBILLED=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"TOT_KWH_UNITS"));
		else  int_UNITSTOBEBILLED= 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_KVARH_UNITS"))
			int_tot_kvarh_units=Integer.parseInt((String)p_doc_userData.pbl_str_getData(str_table_name,"TOT_KVARH_UNITS"));
		else  int_tot_kvarh_units= 0;

		if (p_doc_userData.pbl_bln_isColAvailable(str_table_name, "TOT_MDI_UNITS"))
			dbl_mdi_units=Double.parseDouble((String)p_doc_userData.pbl_str_getData(str_table_name,"TOT_MDI_UNITS"));
		else  dbl_mdi_units= 0;

		if (p_doc_userData.pbl_bln_isColAvailable_str(str_table_name, "UMRD_ID"))
			int_umrdID=Long.parseLong((String)p_doc_userData.pbl_str_getData_str(str_table_name,"UMRD_ID"));
		else int_umrdID = -1;

		if (int_umrdID!=-1)
		{
//			str_query = "update tbl_mrdetail set UMRD_UNITSTOBEBILLED = (select sum(UMRMD_UNITSTOBEBILLED) from tbl_mrmeterdetail where UMRMD_UMRD_ID_REF=(select UMRMD_UMRD_ID_REF from tbl_mrmeterdetail where UMRMD_SETNO=1 and UMRMD_ID="+umrmd_id+")) where  UMRD_ID = (select UMRMD_UMRD_ID_REF from tbl_mrmeterdetail where UMRMD_SETNO=1 and  UMRMD_ID="+umrmd_id+")";
			//str_query = "update tbl_mrdetail set UMRD_UNITSTOBEBILLED ="+int_UNITSTOBEBILLED+"  where UMRD_ID = "+int_umrdID;
			str_query = "UPDATE TBL_MRDETAIL SET UMRD_KVARH_TOTAL_UNITS = "+ int_tot_kvarh_units +",UMRD_MDI_TOTAL_UNITS = "+ dbl_mdi_units +", UMRD_UNITSTOBEBILLED ="+int_UNITSTOBEBILLED+"  where UMRD_ID = "+int_umrdID;
			if (! prv_bln_addTransaction(p_doc_userData, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
				return false;
			}
 		}//end of if
	}

	str_query="update tbl_doc_index set DOC_DOCS_ID_REF = 3 where doc_id = "+int_doc_id;
	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
	str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",(select DOC_CURRENTVERSION  from tbl_doc_index where DOC_ID =  "+int_doc_id+" ),'Submitted for authorization',3,3)";

	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	str_query= "delete from mr_k_tab1 where mr_k_tab1_id = "+ m_int_recID;


	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	str_query= "delete from mr_k_tab2 where mr_k_tab1_id = "+ m_int_recID;


	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	str_query= "delete from mr_mdi_k_tab4 where mr_k_tab1_id = "+ m_int_recID;


	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

//	str_query= "delete from mr_k_tab3 where mr_k_tab1_id = "+ m_int_recID;
//
//
//	if (! prv_bln_addTransaction(p_doc_userData, str_query))
//	{
//		System.out.println("******** Error in qury = "+ str_query);
//		return false;
//	}

	if(p_doc_userData.pbl_bln_CommitTransaction())
	{
		System.out.println("CommitTransaction");
		return true;
	}
	else if(p_doc_userData.pbl_bln_RollbackTransaction())
	{
		System.out.println("RollbackTransaction");
		return false;
	}
	else
	{
		System.out.println("RollbackTransaction failure");
		return false;
	}


}
public boolean pbl_bln_finalizeMRPreEnter(pbl_cls_CMDocument p_doc_userData)
{
	int int_doc_id=-1,int_doc_status;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query="";

	


	while (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
	{
		if (! p_doc_userData.pbl_bln_StartTransaction())
		{
							System.out.println("Transaction not started.------>pbl_vid_finalizeMRPreEnter()");
							return false;
		}
		System.out.println("in while ");
		if(p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED"))
			if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
			{
				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO"))
					int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","BATCHNO"));
				else int_batch_no = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV"))
					int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","SUBDIV"));
				else int_subdiv = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE"))
					str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab2","TYPE");
				else str_doc_type = "";

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID"))
					int_doc_id=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","DOC_ID"));
				else int_doc_id = -1;

				if (int_batch_no==-1 && int_subdiv==-1)
				{
					System.out.println("document status cannot be changed()----> invalid row is selected in mr_cp_tab2");
					continue;
				}

				str_query="select doc_docs_id_ref from  tbl_doc_index where doc_id = "+ int_doc_id;
				p_doc_userData.prt_vid_setQuery(str_query);
				try
				{
					int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
				}
				catch(Exception e)
				{
					System.out.println("pbl_vid_finalizeMRPreEnter()---->Document status of current month not valid");
					return false;
				}
				if (int_doc_status==3)
				{

					System.out.println("{ ? = call FNC_AMENDEDMR_LOADFACTOR("+int_doc_id+") }");
					if(!p_doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_AMENDEDMR_LOADFACTOR("+int_doc_id+") }"))
					{
						System.out.println("MR Patching Agriculture updation failure");
						return false;
					}

					System.out.println("{ ? = call FNC_CREATE_OVERBILLING_DOC("+int_doc_id+") }");
					if(!p_doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_CREATE_OVERBILLING_DOC("+int_doc_id+") }"))
					{
						System.out.println("MR Patching BOD Overbilling updation failure");
						return false;
					}
					if(!p_doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_SET_OVERBILLINGUNITS("+int_doc_id+") }"))
					{
						return false;
					}


//					if(!pbl_bln_reconcile(p_doc_userData, int_doc_id))
//						return false;

					if (!prv_bln_updateMasterDB(int_doc_id, p_doc_userData))
					{

						System.out.println("in pbl_vid_finalizeMRPreEnter Master DB not updated");
						return false;
					}

					str_query = "update tbl_doc_index set doc_docs_id_ref = CASE WHEN doc_docs_id_ref = 3 THEN 6 ELSE 1/0 END, doc_isposted=1 where doc_id = "+int_doc_id;
					if (! prv_bln_addTransaction(p_doc_userData, str_query))
					{
						System.out.println("******** Error in qury = "+ str_query);
						return false;
					}
					str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
					str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",(select DOC_CURRENTVERSION  from tbl_doc_index where DOC_ID =  "+int_doc_id+" ),'Document is Finalized',6,6)";

					if (! prv_bln_addTransaction(p_doc_userData, str_query))
					{
						System.out.println("******** Error in qury = "+ str_query);
						return false;
					}
					//123
					if (! prv_bln_UpdateBillingDocument(p_doc_userData, int_doc_id, int_batch_no, int_subdiv))
					{
						System.out.println("******** Error in Updating Billing Document ");
						return false;
					}




				}
			}//end of if
		if(p_doc_userData.pbl_bln_CommitTransaction())
		{
			System.out.println("CommitTransaction");

		}
		else if(p_doc_userData.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");

		}
		else
		{
			System.out.println("RollbackTransaction failure");

		}

	}//end of while loop



	return true;

}//end of pbl_vid_finalizeMRPreEnter

private boolean prv_bln_UpdateBillingDocument(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno)
{
	String str_query = "select doc_doct_id_ref from tbl_doc_index where doc_id = "+ p_int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	int int_doc_type_id_ref = -1;
	try
	{
		int_doc_type_id_ref = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}catch(Exception e)
	{
		System.out.println("****** Erroor in query = "+str_query);
		e.printStackTrace();
		return false;
	}
	if (int_doc_type_id_ref == 4)
	{
		return prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
	}
	else if (int_doc_type_id_ref == 5)
	{
		if (prv_bln_isOtherTypeDocumentAlreadyPosted(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, 6))
			return prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
		else
		{
			System.out.println("******** Type 6 Document is still not posted ");
		}
	}
	else if (int_doc_type_id_ref == 6)
	{
		if (prv_bln_isOtherTypeDocumentAlreadyPosted(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, 5))
			return prv_bln_changeBillingDocumentStatus(p_doc_userData, p_int_doc_id, p_int_batchno, p_int_subdivno, int_doc_type_id_ref);
		else
		{
			System.out.println("******** Type 5 Document is still not posted ");
		}

	}
	else
	{
		System.out.println("******* invalid doc_type int_doc_type_id_ref = "+ int_doc_type_id_ref);
		return false;
	}
	return true;
}

private boolean prv_bln_isOtherTypeDocumentAlreadyPosted(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno, int p_int_typetocheck)
{
	System.out.println("***** in start of prv_bln_isOtherTypeDocumentAlreadyPosted");
	String str_query="";
	int int_doc_id = 0;
	str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = "+ p_int_typetocheck +" and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = "+ p_int_batchno +") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = "+ p_int_subdivno +") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = "+ p_int_doc_id +")";
	try
	{
		p_doc_userData.prt_vid_setQuery(str_query);
		int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		e.printStackTrace();
		System.out.println("******* Document not exist for type = "+p_int_typetocheck);
		return true;
	}
	int int_doc_status = 0;
	str_query = "select doc_docs_id_ref from tbl_doc_index where doc_id = " + int_doc_id ;
	try
	{
		p_doc_userData.prt_vid_setQuery(str_query);
		int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		e.printStackTrace();
		System.out.println("******* Document status is invalid for type = "+p_int_typetocheck);
		return false;
	}
	if (int_doc_status == 6)
		return true;
	else
		return false;
}
private boolean prv_bln_changeBillingDocumentStatus(pbl_cls_CMDocument p_doc_userData, int p_int_doc_id, int p_int_batchno, int p_int_subdivno, int p_int_type)
{
	String str_query = "";
	int int_billingdoc_id = 0;
	if (p_int_type == 4)
		str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = 43 and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = "+ p_int_batchno +") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = "+ p_int_subdivno +") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = "+ p_int_doc_id +")";
	else
		str_query = "select doc_id from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref where DOCE_CUST_ID_REF = 0 AND doc_doct_id_ref = 44 and doce_b_id_ref = (select b_id from tbl_md_batches where b_no = "+ p_int_batchno +") and doce_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = "+ p_int_subdivno +") and doc_billcyc_id_ref = (select doc_billcyc_id_ref from tbl_doc_index where doc_id = "+ p_int_doc_id +")";
	try
	{
		p_doc_userData.prt_vid_setQuery(str_query);
		int_billingdoc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}catch(Exception e)
	{
		System.out.println("********* Error in getting Billing Document ");
		e.printStackTrace();
		return false;
	}
	str_query = "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
	str_query += int_billingdoc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",0,'Document Ready For Billing',40,40)";

	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	str_query = "update tbl_doc_index set doc_docs_id_ref = 40 where doc_id = "+ int_billingdoc_id;

	if (! prv_bln_addTransaction(p_doc_userData, str_query))
	{
		System.out.println("******** Error in qury = "+ str_query);
		return false;
	}

	return true;
}
public boolean pbl_bln_finalizeMRPreEnter2(pbl_cls_CMDocument p_doc_userData)
{

	int int_doc_id,int_doc_status;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query="";

	int_doc_id=prv_int_getDocumentID("mr_vd_tab1");
	if (int_doc_id== -1)
		return false;

	str_query="select doc_docs_id_ref from  tbl_doc_index where doc_id = "+int_doc_id;
	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("pbl_vid_generateMRPreEnter2()---->Status of Document id "+int_doc_id+" is not valid");
		return false;
	}

	if (p_doc_userData.pbl_bln_isNextRowAvailable("mr_vd_tab1"))
	{

		if (p_doc_userData.pbl_bln_isColAvailable("mr_vd_tab1", "BATCHNO"))
			int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_vd_tab1","BATCHNO"));
		else int_batch_no = -1;

		if (p_doc_userData.pbl_bln_isColAvailable("mr_vd_tab1", "SUBDIV"))
			int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_vd_tab1","SUBDIV"));
		else int_subdiv = -1;
	}
	else
		return false;


	if (int_batch_no==-1 && int_subdiv==-1)
	{
		System.out.println("document status cannot be changed()----> invalid row is selected in mr_cp_tab2");
		return false;
	}

	if (int_doc_status==3)
	{


		if (! p_doc_userData.pbl_bln_StartTransaction())
		{
			System.out.println("Transaction not started.------>pbl_vid_finalizeMRPreEnter()");
			return false;
		}

		if(!pbl_bln_reconcile(p_doc_userData, int_doc_id))
			return false;

		if (!prv_bln_updateMasterDB(int_doc_id, p_doc_userData))
		{

			System.out.println("in pbl_vid_finalizeMRPreEnter Master DB not updated");
			return false;
		}
		str_query = "update tbl_doc_index set doc_docs_id_ref = 6, doc_isposted=1 where doc_id = "+int_doc_id;
		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
		str_query += int_doc_id+" , sysdate, "+ m_int_UserID +","+m_int_OU_ID+",(select DOC_CURRENTVERSION  from tbl_doc_index where DOC_ID =  "+int_doc_id+" ),'Document is Finalized',6,6)";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		//123
		if (! prv_bln_UpdateBillingDocument(p_doc_userData, int_doc_id, int_batch_no, int_subdiv))
		{
			System.out.println("******** Error in Updating Billing Document ");
			return false;
		}

		if(p_doc_userData.pbl_bln_CommitTransaction())
		{
			System.out.println("CommitTransaction");
            return true;

		}
		else if(p_doc_userData.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}





		///////////////////////////////////////////////
//		if (! p_doc_userData.pbl_bln_StartTransaction())
//		{
//			System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter2()");
//			return false;
//		}
//		if (!prv_bln_updateMasterDB(int_doc_id, p_doc_userData))
//		{
//			System.out.println("in pbl_vid_finalizeMRPreEnter Master DB not updated");
//			return false;
//		}
//
//
//		str_query = "update tbl_doc_index set doc_docs_id_ref = 6 where doc_id = "+int_doc_id;
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//
//		str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
//		str_query += int_doc_id+" , sysdate, 0,0,(select max(DOCH_VERSION)  from tbl_doc_history where DOCH_DOC_ID_REF =  "+int_doc_id+" ),'Document is Finalized',6,6)";
//
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}

	}//end of if
	else
	{
		System.out.println("Document cannot be finalized. It is either already finalized or not in state to finalize");
		return false;
	}


//	if(p_doc_userData.pbl_bln_CommitTransaction())
//	{
//		System.out.println("CommitTransaction");
//		return true;
//	}
//	else if(p_doc_userData.pbl_bln_RollbackTransaction())
//	{
//		System.out.println("RollbackTransaction");
//		return false;
//	}
//	else
//	{
//		System.out.println("RollbackTransaction failure");
//		return false;
//	}

//	System.out.println("after while");
//return true;

}//end of pbl_vid_finalizeMRPreEnter2





/*
public boolean pbl_bln_finalizeMRPreEnter2(pbl_cls_CMDocument p_doc_userData)
{

	int int_doc_id,int_doc_status;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query="";

	int_doc_id=prv_int_getDocumentID("mr_vd_tab1");


	while (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
	{
		System.out.println("in while ");
		if(p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED"))
			if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
			{
				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO"))
					int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","BATCHNO"));
				else int_batch_no = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV"))
					int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","SUBDIV"));
				else int_subdiv = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE"))
					str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab2","TYPE");
				else str_doc_type = "";

				if (int_batch_no==-1 && int_subdiv==-1)
				{
					System.out.println("document status cannot be changed()----> invalid row is selected in mr_cp_tab2");
					continue;
				}

				str_query="select doc_id,doc_docs_id_ref from  tbl_doc_entities inner join tbl_doc_index on tbl_doc_entities.doce_doc_id_ref =  tbl_doc_index.doc_id inner join tbl_doc_types on tbl_doc_index.doc_doct_id_ref=tbl_doc_types.doct_id inner join tbl_md_billingcycles on tbl_doc_index.doc_billcyc_id_ref=tbl_md_billingcycles.billcyc_id  ";
				str_query+="where   tbl_md_billingcycles.billcyc_iscurrent = '01' ";
				str_query+="and doce_b_id_ref='"+ int_batch_no+"' and doce_ou_id_ref='" + int_subdiv+ "' ";
				str_query+= "and doct_name like '" +str_doc_type+ "%' ";

				p_doc_userData.prt_vid_setQuery(str_query);

				try
				{
					int_doc_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
				}

				catch(Exception e)
				{
					System.out.println("pbl_vid_generateMRPreEnter()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not valid");return;
				}
				try
				{
					int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
				}
				catch(Exception e)
				{
					System.out.println("pbl_vid_generateMRPreEnter()---->Document status of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not valid");return;
				}
					if (int_doc_status==3)
					{
						if (!prv_bln_updateMasterDB(int_doc_id))
						{
							System.out.println("in pbl_vid_finalizeMRPreEnter Master DB not updated");
							return;
						}
						str_query = "update tbl_doc_index set doc_docs_id_ref = 6 where doc_id = "+int_doc_id;
						p_doc_userData.prt_vid_setQuery(str_query);
						if (p_doc_userData.pbl_bln_executeQuery())
							System.out.println("Successfull\t"+	str_query);
						else
							System.out.println("Unsuccessfull\t"+	str_query);
						str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
						str_query += int_doc_id+" , sysdate, 0,0,(select max(DOCH_VERSION)  from tbl_doc_history where DOCH_DOC_ID_REF =  "+int_doc_id+" ),'finalized',6,6)";

						p_doc_userData.prt_vid_setQuery(str_query);
						if (p_doc_userData.pbl_bln_executeQuery())
							System.out.println("Successfull\t"+	str_query);
						else
							System.out.println("Unsuccessfull\t"+	str_query);
					}
			}//end of if

	}//end of while loop
	System.out.println("after while");


}//end of pbl_vid_finalizeMRPreEnter2
*/
private boolean prv_bln_updateMasterDB(int p_doc_id, pbl_cls_CMDocument doc_userData)
{
	// iDempiere: FNC_UPDATE_MR_HISTORY has 8 parameters up to V1.7 (team lead source) and 9 in the version Compiere.jar calls
	final boolean bln_historyHasAge = DB.getSQLValueEx(null, "SELECT COUNT(*) FROM user_arguments WHERE object_name = 'FNC_UPDATE_MR_HISTORY' AND package_name IS NULL AND position > 0") >= 9;


	int int_prv_ms = 0;
	String str_query="";
	//****************************************************************************** 24-03-2010

	str_query = "SELECT DOC_DOCT_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+p_doc_id;
	doc_userData.prt_vid_setQuery(str_query);
	int doc_type = Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));

	if (doc_type == 4)
	{
		System.out.println(new Date().toString());
//		if(!doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_DEFECTIVE_TO_HEALTHY("+p_doc_id+") }"))
//		{
//			System.out.println("Error in MR History Updation ");
//			doc_userData.pbl_bln_RollbackTransaction();
//			return false;
//		}
		System.out.println(new Date().toString());
	}

	//******************************************************************************

	/*str_query = " UPDATE tbl_mrmeterdetail SET UMRMD_DEFECTIVEAGE = NVL(UMRMD_DEFECTIVEAGE,0) + 1 "+
				" WHERE UMRMD_UMRD_ID_REF in (SELECT UMRD_ID FROM TBL_MRDETAIL WHERE TBL_MRDETAIL.UMRD_DOC_ID_REF = "+p_doc_id+")"+
				" AND tbl_mrmeterdetail.UMRMD_METERSTATUS = " + (doc_type == 4 ? 6 : 4) ;

	if (! prv_bln_addTransaction(doc_userData, str_query))
	{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
	}*/
	str_query = " SELECT DISTINCT UMRD_CUST_ID_REF "
	  			+" FROM (SELECT   "
	  			+" UMRD_ID, "
	  			+" UMRD_CUST_ID_REF, "
	  			+" DOC_DOCT_ID_REF AS UMRD_DOCT_ID_REF "
	  			+" FROM TBL_DOC_INDEX  "
	  			+" INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND UMRD_VERSION = DOC_CURRENTVERSION "
	  			+" WHERE UMRD_DOC_ID_REF = " + p_doc_id + " "
	  			+" AND DOC_DOCS_ID_REF = 3)  "
	  			+" INNER JOIN TBL_MRMETERDETAIL "
	  			+" ON UMRD_ID = UMRMD_UMRD_ID_REF  "
	  			+" WHERE UMRMD_METERSTATUS IN (DECODE(UMRD_DOCT_ID_REF,4,1,5,6,6,6), DECODE(UMRD_DOCT_ID_REF,4,2,5,7,6,7)) ";
	if(doc_userData.pbl_bln_addNewTable("TBL_MCO_RECORDS",str_query))
		System.out.println("Table created successfully : TBL_MCO_RECORDS");
	else
	{
		System.out.println("Table not created successfully : TBL_MCO_RECORDS");
		return false;
	}
	int int_cust_id_ref = 0;

	while (doc_userData.pbl_bln_isNextRowAvailable("TBL_MCO_RECORDS"))
	{
		int_cust_id_ref = 0;
		if (doc_userData.pbl_bln_isColAvailable("TBL_MCO_RECORDS", "UMRD_CUST_ID_REF"))
			int_cust_id_ref=Integer.parseInt((String)doc_userData.pbl_str_getData("TBL_MCO_RECORDS","UMRD_CUST_ID_REF"));
		else int_cust_id_ref = -1;
		if (int_cust_id_ref > 0)
		{
				pbl_cls_MCODocument obj_MCODocumentnew = new pbl_cls_MCODocument(m_int_UserID);
				if (!obj_MCODocumentnew.pbl_bln_postMCO(doc_userData, int_cust_id_ref))
				{
					System.out.println("****** Error in updating MCO Document");
					return false;
				}
		}
	}
	doc_userData.pbl_vid_removeTable("TBL_MCO_RECORDS");

	str_query = "";

	str_query+=" SELECT UMRMD_ID, UMRMD_CMD_METER_ID_REF, UMRD_CUST_ID_REF, ";
	str_query+=" UMRD_UNITSTOBEBILLED,UMRMD_UNITSTOBEBILLED,UMRD_KVARH_TOTAL_UNITS,UMRD_MDI_TOTAL_UNITS,  ";
	str_query+=" UMRMD_RESETNO, ";
	str_query+=" UMRMD_METERSTATUS, " ;
	str_query+=" UMRMD_PRESENTREADING, UMRMD_PREVIOUSREADING, UMRMD_METERCATEGORY,UMRMD_LOCKTIMEREAD, UMRMD_SETNO, UMRD_ID,UMRD_BILLCYC_ID_REF,UMRD_CUSTOMERSTATUS, UMRD_DOCT_ID_REF, UMRMD_DEFECTIVEAGE  , UMRMD_PREVOUSMETERSTATUS,SAMETOSAMEREADINGAGE "; // SAMETOSAMEREADINGAGE: Compiere.jar
	str_query+=" FROM (SELECT ";
	str_query+=" TBL_MRDETAIL.*, ";
	str_query+=" DOC_BILLCYC_ID_REF AS UMRD_BILLCYC_ID_REF,DOC_DOCT_ID_REF AS UMRD_DOCT_ID_REF,NVL(CEA_SAMETOSAMEREADINGAGE,0) SAMETOSAMEREADINGAGE ";
	str_query+=" FROM TBL_DOC_INDEX ";
	str_query+=" INNER JOIN TBL_MRDETAIL ON UMRD_DOC_ID_REF = DOC_ID AND UMRD_VERSION = DOC_CURRENTVERSION LEFT OUTER JOIN TBL_MD_CUSTOMEREXCEPTIONAGE ON CEA_CUST_ID_REF=UMRD_CUST_ID_REF ";
	str_query+=" WHERE DOC_DOCT_ID_REF = "+doc_type;
	str_query+=" AND DOC_DOCS_ID_REF =3) ";
	str_query+=" inner join tbl_mrmeterdetail ";
	str_query+=" ON UMRD_ID = UMRMD_UMRD_ID_REF ";
	str_query+=" where UMRD_DOC_ID_REF = " + p_doc_id + " ";


	if(doc_userData.pbl_bln_addNewTable("tbl_mrdetail",str_query))
		System.out.println("Table created successfully : tbl_mrdetail");
	else
	{
		System.out.println("Table not created successfully : tbl_mrdetail");
		return false;
	}

	int int_meterID,int_custID, int_resetno,int_setno,int_ms, int_prs_mr, int_prv_mr, int_unitstobebilled,int_unitstobebilled_, int_category,int_LockTimeRead;

//	int_UMRD_ID,  change from int to long by Najib ullah
	int int_Billcyc_ID, int_Cust_Status, int_Doct_ID,int_kvarh_units, int_mdi_units, int_defective_age=0,  int_cta_id_Ref = 0;
	long int_UMRD_ID , int_UMRMD_ID = 0 ;

	System.out.println("Befor while loop..........................");
	while (doc_userData.pbl_bln_isNextRowAvailable("tbl_mrdetail"))
	{

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_METERCATEGORY"))
			int_category=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_METERCATEGORY"));
		else int_category = -1;

		if (doc_userData.pbl_bln_isColAvailable_str("tbl_mrdetail", "UMRMD_ID"))
			int_UMRMD_ID=Long.parseLong((String)doc_userData.pbl_str_getData_str("tbl_mrdetail","UMRMD_ID"));
		else int_UMRMD_ID = -1;

		if (doc_userData.pbl_bln_isColAvailable_str("tbl_mrdetail", "UMRD_ID"))
			int_UMRD_ID=Long.parseLong((String)doc_userData.pbl_str_getData_str("tbl_mrdetail","UMRD_ID"));
		else int_UMRD_ID = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_BILLCYC_ID_REF"))
			int_Billcyc_ID=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_BILLCYC_ID_REF"));
		else int_Billcyc_ID = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_CUSTOMERSTATUS"))
			int_Cust_Status=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_CUSTOMERSTATUS"));
		else int_Cust_Status = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_DOCT_ID_REF"))
			int_Doct_ID=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_DOCT_ID_REF"));
		else int_Doct_ID = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_LOCKTIMEREAD"))
			int_LockTimeRead=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_LOCKTIMEREAD"));
		else int_LockTimeRead = 0;

		System.out.println("in while loop.........................." + int_UMRMD_ID);

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_CMD_METER_ID_REF"))
			int_meterID=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_CMD_METER_ID_REF"));
		else int_meterID = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_CUST_ID_REF"))
			int_custID=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_CUST_ID_REF"));
		else int_custID = -1;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_UNITSTOBEBILLED"))
			int_unitstobebilled=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_UNITSTOBEBILLED"));
		else int_unitstobebilled = -1;
		
		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_UNITSTOBEBILLED"))
			int_unitstobebilled_=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_UNITSTOBEBILLED"));
		else int_unitstobebilled_ = -1;
		
		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_KVARH_TOTAL_UNITS"))
			int_kvarh_units=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_KVARH_TOTAL_UNITS"));
		else int_kvarh_units = 0;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRD_MDI_TOTAL_UNITS"))
			int_mdi_units=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRD_MDI_TOTAL_UNITS"));
		else int_mdi_units = 0;


		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_RESETNO"))
			int_resetno=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_RESETNO"));
		else int_resetno = 0;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_SETNO"))
			int_setno=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_SETNO"));
		else int_setno = 0;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_METERSTATUS"))
			int_ms=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_METERSTATUS"));
		else int_ms = 0;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_PREVOUSMETERSTATUS"))
			int_prv_ms=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PREVOUSMETERSTATUS"));
		else int_prv_ms = 0;

		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_DEFECTIVEAGE"))
			int_defective_age=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_DEFECTIVEAGE"));
		else int_defective_age = 0;


		if (doc_type == 4)
		{
			if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_PREVIOUSREADING"))
				int_prv_mr=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PREVIOUSREADING"));
			else int_prv_mr = 0;
		}
		else
			int_prv_mr = 0;


//		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "UMRMD_PRESENTREADING"))
//			int_prs_mr=Integer.parseInt((String)doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING"));
//		else int_prs_mr = -1;

      

		if((doc_type == 4 && int_ms == 6) || (doc_type != 4 && int_ms == 4))
		{
			str_query = " UPDATE tbl_mrmeterdetail SET UMRMD_DEFECTIVEAGE = NVL(UMRMD_DEFECTIVEAGE,0) + 1 "+
			" WHERE UMRMD_ID = "+ int_UMRMD_ID;


			if (! prv_bln_addTransaction(doc_userData, str_query))
			{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
			}
		}
		 String str_cust_cta = " SELECT NVL(CUST_CTA_ID_rEF,0)   fROM TBL_MD_CUSTOMERS WHERE CUST_ID =  "+int_custID;
	       doc_userData.prt_vid_setQuery(str_cust_cta);
	        int_cta_id_Ref =  Integer.parseInt(doc_userData.pbl_bln_executeQuery(1));
	        System.out.println(" int_cta_id_Ref is " +int_cta_id_Ref);
		
		
	System.out.println("int_meterID = " + int_meterID);
//	System.out.println("int_prs_mr = " + int_prs_mr);
	System.out.println("int_unitstobebilled = " + int_unitstobebilled);
	//System.out.println("int_custID = " + int_custID);

		if((int_meterID==-1|| int_unitstobebilled_ ==-1) && int_cta_id_Ref != 1)
		{
			System.out.println("in prv_bln_updateMasterDB() any thig is missing");
			if(doc_userData.pbl_bln_RollbackTransaction())
			{
				System.out.println("RollbackTransaction");
				return false;
			}
			else
			{
				System.out.println("RollbackTransaction failure");
				return false;
			}

		}

		if(int_cta_id_Ref == 1 && int_category == 1 && (int_setno == 3 || int_setno == 4) )
		{
			str_query = "UPDATE TBL_MRDETAIL SET UMRD_EXPUNITS = NVL(UMRD_EXPUNITS,0) + "+ int_unitstobebilled_ +" WHERE UMRD_ID = "+int_UMRD_ID;
			if (! prv_bln_addTransaction(doc_userData, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
				return false;
			}
		}
		
		if ((int_Cust_Status != 0 || int_Cust_Status != 3) && int_category == 1 && int_setno == 1 )
		{
			str_query = "UPDATE TBL_MRDETAIL SET UMRD_UNITS_CHARGED = "+ int_unitstobebilled +" WHERE UMRD_ID = "+int_UMRD_ID;
			if (! prv_bln_addTransaction(doc_userData, str_query))
			{
				System.out.println("******** Error in qury = "+ str_query);
				return false;
			}

		}
		
//		if ((int_Cust_Status == 0 || int_Cust_Status == 3) && int_category == 1 && int_setno == 1 )
		// Compiere.jar: also General customers with a same-to-same age, and the age as 9th parameter. Only when the DB function has it
		int int_sametosameage = -1;
		if (doc_userData.pbl_bln_isColAvailable("tbl_mrdetail", "SAMETOSAMEREADINGAGE"))
			int_sametosameage = Integer.parseInt(doc_userData.pbl_str_getData("tbl_mrdetail","SAMETOSAMEREADINGAGE"));
		if ((int_Cust_Status == 0 || int_Cust_Status == 3 || (doc_type == 4 && int_prv_ms == 4 && int_ms == 0)
				|| (bln_historyHasAge && doc_type == 4 && int_sametosameage > 0 && int_unitstobebilled > 0)) && int_category == 1 && int_setno == 1 )
		{
			//Update MR History here
			//int_custID,int_Billcyc_ID,int_Cust_Status,int_UMRD_ID,int_Doct_ID,int_unitstobebilled


			if(!doc_userData.pbl_bln_StartTransaction_CS("{ ? = call FNC_UPDATE_MR_HISTORY("+int_custID+","+int_Billcyc_ID+","+int_Cust_Status+","+int_UMRD_ID+","+int_Doct_ID+","+int_unitstobebilled+","+int_kvarh_units+","+int_mdi_units+(bln_historyHasAge ? ","+int_sametosameage : "")+") }"))
			{
				System.out.println("Error in MR History Updation ");
//				System.out.println("Error in MR History Updation "+int_custID);
				doc_userData.pbl_bln_RollbackTransaction();
				return false;
			}

		}
//		if (((doc_type == 4 && (int_ms == 1 || int_ms == 2)) || (doc_type > 4 && (int_ms == 6 || int_ms == 7))) /*&& int_setno == 1*/)
//		{
//			pbl_cls_MCODocument obj_MCODocumentnew = new pbl_cls_MCODocument();
//			//public boolean pbl_bln_postMCO(org.compiere.apps.cm.pbl_cls_Document p_userDoc, int p_int_CustID);
//			System.out.println("************************************************************************ Before calling pbl_bln_postMCO(doc_userData, int_custID) ");
//			if (!obj_MCODocumentnew.pbl_bln_postMCO(doc_userData, int_custID))
//			{
//				System.out.println("****** Error in updating MCO Document");
//				return false;
//			}
//			System.out.println("************************************************************************ After calling pbl_bln_postMCO(doc_userData, int_custID) ");
//		}

		if (doc_type==4)
		{

//			if(int_ms==4)
//				str_query = "update tbl_md_customermeterdetails set  CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_METERSTATUS = " +int_ms+" where CMD_METER_ID = "+int_meterID ;
//			else
				//str_query = "update tbl_md_customermeterdetails set CMD_LOCKTIMEREAD = "+int_LockTimeRead+", CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_METERSTATUS = (CASE WHEN " +int_ms+" IN (1,2,9) THEN -2 ELSE " +int_ms+" END), CMD_DEFECTIVEAGE = NVL(CMD_DEFECTIVEAGE,0) + "+ ( doc_type == 4 ? (int_ms == 6 ? 1 : 0) : (int_ms == 4 ? 1 : 0) ) +" where CMD_METER_ID =  "+int_meterID;
				if(int_ms == 1 || int_ms == 2)
				{
					str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSMETERSTATUS = -2, CMD_METERSTATUS = -2  where CMD_METER_ID =  "+int_meterID;
					if (! prv_bln_addTransaction(doc_userData, str_query))
					{
						System.out.println("******** Error in qury = "+ str_query);
						return false;
					}


					str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_METERSTATUS = " +int_ms+"  where CMD_METERSTATUS >= 0 AND (CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY) = (SELECT CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY FROM TBL_MD_CUSTOMERMETERDETAILS WHERE CMD_METER_ID = "+int_meterID+")";
					if (! prv_bln_addTransaction(doc_userData, str_query))
					{
						System.out.println("******** Error in qury = "+ str_query);
						return false;
					}
				}
				else
				{
					if (int_ms == 4)
					{
						if (int_LockTimeRead == 0)
						{
							int_LockTimeRead = int_prv_mr;
						}
					}
					else
						int_LockTimeRead = 0;

//					str_query = "update tbl_md_customermeterdetails set CMD_LOCKTIMEREAD = "+int_LockTimeRead+", CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_METERSTATUS = (CASE WHEN " +int_ms+" IN (1,2,9) THEN -2 ELSE " +int_ms+" END), CMD_DEFECTIVEAGE = "+ ( doc_type == 4 ? (int_ms == 6 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") : (int_ms == 4 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") ) +" where CMD_METER_ID  =  "+int_meterID;

						// ADDING CONDATION OF METERSTATUS  Becouse in mco case when installing 1 instead of 2 then it make active old meter disconnected due to MCO
						str_query = "update tbl_md_customermeterdetails set CMD_LOCKTIMEREAD = "+int_LockTimeRead+", CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_METERSTATUS = (CASE WHEN " +int_ms+" IN (1,2,9) THEN -2 ELSE " +int_ms+" END), CMD_DEFECTIVEAGE = "+ ( doc_type == 4 ? (int_ms == 6 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") : (int_ms == 4 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") ) +" where CMD_METERSTATUS <> -2 AND CMD_METER_ID  =  "+int_meterID;

					if (! prv_bln_addTransaction(doc_userData, str_query))
					{
						System.out.println("******** Error in qury = "+ str_query);
						return false;
					}
				}

		}
		else if (doc_type == 5)
		{


			//////////////////////////////////////////////////////////////
			if(int_ms == 6 || int_ms == 7)
			{
				str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSMETERSTATUS = -2, CMD_METERSTATUS = -2  where CMD_METER_ID =  "+int_meterID;
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
				str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_RESETNO = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_RESETNO")+" , CMD_METERSTATUS = " +int_ms+"  where CMD_METERSTATUS >= 0 AND (CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY) = (SELECT CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY FROM TBL_MD_CUSTOMERMETERDETAILS WHERE CMD_METER_ID = "+int_meterID+")";
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
			}
			else
			{
				str_query = "update tbl_md_customermeterdetails set  CMD_LOCKTIMEREAD = 0,  CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_RESETNO = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_RESETNO")+", CMD_METERSTATUS = (CASE WHEN " +int_ms+" IN (1,2,9) THEN -2 ELSE " +int_ms+" END) , CMD_DEFECTIVEAGE = "+ ( doc_type == 4 ? (int_ms == 6 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") : (int_ms == 4 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") ) +" where CMD_METER_ID = "+int_meterID;
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
			}
			/////////////////////////////////////////////////////////////


		}
		else if (doc_type==6)
		{

			//////////////////////////////////////////////////////////////
			if(int_ms == 6 || int_ms == 7)
			{
				str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSMETERSTATUS = -2, CMD_METERSTATUS = -2  where CMD_METER_ID =  "+int_meterID;
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
				str_query = "update tbl_md_customermeterdetails set CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_RESETNO = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_RESETNO")+" , CMD_METERSTATUS = " +int_ms+"  where CMD_METERSTATUS >= 0 AND (CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY) = (SELECT CMD_CUST_ID_REF,CMD_SETNO,CMD_METERCATEGORY FROM TBL_MD_CUSTOMERMETERDETAILS WHERE CMD_METER_ID = "+int_meterID+")";
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
			}
			else
			{
				str_query = "update tbl_md_customermeterdetails set CMD_LOCKTIMEREAD = 0,  CMD_PREVIOUSREADING = CMD_PRESENTREADING ,CMD_PREVIOUSMETERSTATUS = CMD_METERSTATUS , CMD_PRESENTREADING = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_PRESENTREADING")+" , CMD_METERSTATUS = (CASE WHEN " +int_ms+" IN (1,2,9) THEN -2 ELSE " +int_ms+" END) , CMD_RESETNO = "+doc_userData.pbl_str_getData("tbl_mrdetail","UMRMD_RESETNO")+" , CMD_DEFECTIVEAGE = "+ ( doc_type == 4 ? (int_ms == 6 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") : (int_ms == 4 ? " NVL(CMD_DEFECTIVEAGE,0) + 1 " : " 0 ") ) +"  where CMD_METER_ID = "+int_meterID;
				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
			}
			/////////////////////////////////////////////////////////////
		}





		//*********** updated 19062009 ********

		if (doc_type==4)
		{

			if ( int_prv_ms != 4 &&  int_ms == 4 )
			{
				str_query = "update tbl_md_customermeterdetails set CMD_LOCKTIMEREAD = "+int_LockTimeRead+" where CMD_METER_ID = "+int_meterID;

				if (! prv_bln_addTransaction(doc_userData, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}
			}

		}
		//***************************************

/*		if (int_setno==1)
		{
			//for update tbl_md_customeraccrount table
				//str_query = "update tbl_md_customeraccount set CA_TOTALKWHUNITS = "+int_unitstobebilled+"  where CMD_CUST_ID_REF = "+int_custID+" and CA_BILLCYC_ID_REF = (select DOC_BILLCYC_ID_REF from tbl_doc_index where doc_id ="+p_doc_id+")";
				str_query = "insert into tbl_md_customeraccount(CA_CUST_ID_REF,CA_BILLCYC_ID_REF,CA_TOTALKWHUNITS) values ( "+int_custID+" , (select DOC_BILLCYC_ID_REF from tbl_doc_index where doc_id ="+p_doc_id+") , "+int_unitstobebilled+")" ;
			if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		}
*/

	}//end of while()

	doc_userData.pbl_vid_removeTable("tbl_mrdetail");

	return true;
}

public boolean pbl_bln_allowMREditing(pbl_cls_CMDocument p_doc_userData)
{
	int int_doc_id=-1,int_doc_status=-1;
	int int_batch_no=-1,int_subdiv=-1;
	String str_doc_type="",str_query="";
	while (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
	{
		System.out.println("in while ");

		if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
		{
			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO"))
				int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","BATCHNO"));
			else int_batch_no = -1;

			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV"))
				int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","SUBDIV"));
			else int_subdiv = -1;

			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE"))
				str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab2","TYPE");
			else str_doc_type = "";

			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID"))
				int_doc_id=Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2","DOC_ID"));
			else
				int_doc_id = -1;

			if (int_doc_id == -1)
			{
				System.out.println("document id invalid ");
				continue;
			}

			str_query="SELECT DOC_DOCS_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ int_doc_id;

			p_doc_userData.prt_vid_setQuery(str_query);

			try
			{
				int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("pbl_vid_editingallowed()---->Document status of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");return false;
			}
			System.out.println("***** int_doc_status = "+ int_doc_status);
			if (int_doc_status == 3)
			{
				if(prv_bln_prepareDataForAllowEdit(int_doc_id))
					System.out.println("******* Status is updated agaist document id = "+ int_doc_id);
				else
				{
					System.out.println("******* Failure status is not updated agaist document id = "+ int_doc_id);
					return false;
				}

			}
			else
			{
				System.out.println("Document current status is not valid for editing allowed");
				return false;
			}

		}//end of if
	}//end of while()
	return true;

}//end of pbl_vid_allowMREditing


//private boolean prv_bln_prepareDataForAllowEdit(int p_int_doc_id)
//{
//		pbl_cls_CMDocument userDoc = new pbl_cls_CMDocument();
//		String str_query = "";
//		int int_doc_currentversion = 0;
//		str_query = "SELECT DOC_CURRENTVERSION + 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id;
//		try
//		{
//			userDoc.prt_vid_setQuery(str_query);
//			int_doc_currentversion = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
//		}catch(Exception e)
//		{
//			System.out.println("***** Error in getting DOC_CURRENTVERSION ");
//			return false;
//		}

//		str_query = "SELECT * FROM TBL_MRDETAIL inner join TBL_DOC_INDEX on  UMRD_DOC_ID_REF = doc_id AND UMRD_VERSION = DOC_CURRENTVERSION and DOC_ID = "+ p_int_doc_id ;
//		if (!userDoc.pbl_bln_addNewTable("TBL_MRDETAIL",str_query))
//		{
//			System.out.println("**** Error in adding TBL_MRDETAIL table");
//			return false;
//		}

//		if (! userDoc.pbl_bln_StartTransaction())
//		{
//			System.out.println("Transaction not started.------>prv_bln_prepareDataForAllowEdit()");
//			return false;
//		}
//		str_query = " INSERT INTO TBL_MRMASTER ( "
//					+" UMRM_CONNCATEGORY, "
//					+" UMRM_VERSION, "
//					+" UMRM_DOC_ID_REF, "
//					+" UMRM_NOOFMRRECORDS, "
//					+" UMRM_MRRECORDSENTERED, "
//					+" UMRM_NOOFEXCEPTIONS, "
//					+" UMRM_TOTALUNITS ) "
//					+" SELECT  "
//					+" UMRM_CONNCATEGORY, "
//					+  int_doc_currentversion + " , "
//					+" UMRM_DOC_ID_REF, "
//					+" UMRM_NOOFMRRECORDS, "
//					+" UMRM_MRRECORDSENTERED, "
//					+" UMRM_NOOFEXCEPTIONS, "
//					+" UMRM_TOTALUNITS  "
//					+" FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF = "+ p_int_doc_id
//					+" AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id +" ) ";
//
//		if (! prv_bln_addTransaction(userDoc, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
/*		while (userDoc.pbl_bln_isNextRowAvailable("TBL_MRDETAIL"))
		{
			int int_umrd_id = 0;
			str_query = "SELECT UMRD_ID.NEXTVAL FROM DUAL";
			userDoc.prt_vid_setQuery(str_query);
			try
			{
				int_umrd_id = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
			}catch(Exception e)
			{
				System.out.println("***** Error in getting UMRD_ID.NEXTVAL ");
				return false;
			}*/

//			str_query = "INSERT INTO TBL_MRDETAIL ( "
//						+" UMRD_ID, "
//						+" UMRD_CUST_ID_REF, "
//						+" UMRD_CONSUMERNO, "
//						+" UMRD_TOTALNOOFSETS, "
//						+" UMRD_UNITSTOBEBILLED, "
//						+" UMRD_REMARKS, "
//						+" UMRD_TRF_ID_REF, "
//						+" UMRD_LOAD, "
//						+" UMRD_CUSTOMERSTATUS, "
//						+" UMRD_DOC_ID_REF, "
//						+" UMRD_VERSION "
//						+" ) "
//						+" SELECT "
//						+" UMRD_ID.NEXTVAL, "
//						+" UMRD_CUST_ID_REF, "
//						+" UMRD_CONSUMERNO, "
//						+" UMRD_TOTALNOOFSETS, "
//						+" UMRD_UNITSTOBEBILLED, "
//						+" UMRD_REMARKS, "
//						+" UMRD_TRF_ID_REF, "
//						+" UMRD_LOAD, "
//						+" UMRD_CUSTOMERSTATUS, "
//						+" UMRD_DOC_ID_REF, "
//						+ int_doc_currentversion +" "
//						+" FROM TBL_MRDETAIL mrdselect inner join TBL_DOC_INDEX on  mrdselect.UMRD_DOC_ID_REF = doc_id AND mrdselect.UMRD_VERSION = DOC_CURRENTVERSION and DOC_ID = "+ p_int_doc_id	;
//						+" VALUES( "
//						+ int_umrd_id + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUST_ID_REF") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CONSUMERNO") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TOTALNOOFSETS") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_UNITSTOBEBILLED") + " , "
//						+ "'"+userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_REMARKS") + "' , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TRF_ID_REF") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_LOAD") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUSTOMERSTATUS") + " , "
//						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_DOC_ID_REF") + " , "
//						+  int_doc_currentversion + " )";

//				if (! prv_bln_addTransaction(userDoc, str_query))
//				{
//					System.out.println("******** Error in qury = "+ str_query);
//					return false;
//				}
//
//				str_query = " INSERT INTO TBL_MRMETERDETAIL ( "
//						+" UMRMD_ID, "
//						+" UMRMD_SETNO, "
//						+" UMRMD_METERCATEGORY, "
//						+" UMRMD_PRESENTREADING, "
//						+" UMRMD_METERSTATUS, "
//						+" UMRMD_RESETNO, "
//						+" UMRMD_UNITSADJUSTED, "
//						+" UMRMD_UNITSADVANCED, "
//						+" UMRMD_MULTIPLYINGFACTOR, "
//						+" UMRMD_CONSUMPTIONCODE, "
//						+" UMRMD_UMRD_ID_REF, "
//						+" UMRMD_UNITSADJUSTMENTREASON, "
//						+" UMRMD_F_ID_REF, "
//						+" UMRMD_UNITSTOBEBILLED, "
//						+" UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED ) "
//						+" SELECT  "
//						+" UMRMD_ID.NEXTVAL, "
//						+" UMRMD_SETNO, "
//						+" UMRMD_METERCATEGORY, "
//						+" UMRMD_PRESENTREADING, "
//						+" UMRMD_METERSTATUS, "
//						+" UMRMD_RESETNO, "
//						+" UMRMD_UNITSADJUSTED, "
//						+" UMRMD_UNITSADVANCED, "
//						+" UMRMD_MULTIPLYINGFACTOR, "
//						+" UMRMD_CONSUMPTIONCODE, "
//						+" newMRDetail.umrd_id , "
//						+" UMRMD_UNITSADJUSTMENTREASON, "
//						+" UMRMD_F_ID_REF, "
//						+" UMRMD_UNITSTOBEBILLED, "
//						+" UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED "
//						+" FROM TBL_MRMETERDETAIL "
//						+" inner join tbl_mrdetail oldMRDetail on UMRMD_UMRD_ID_REF = UMRD_ID "
//						+" inner join tbl_mrdetail newMRDetail on newMRDetail.UMRD_Doc_ID_REF = oldMRDetail.UMRD_Doc_ID_REF and newMRDetail.UMRD_Cust_id_Ref = oldMRDetail.UMRD_Cust_id_Ref and newMRDetail.UMRD_Version = "+int_doc_currentversion
//						+" WHERE UMRD_DOC_ID_REF = "+ p_int_doc_id;
//
//				if (! prv_bln_addTransaction(userDoc, str_query))
//				{
//					System.out.println("******** Error in qury = "+ str_query);
//					return false;
//				}


//		}// end of while
//
//		str_query = "UPDATE TBL_DOC_INDEX SET DOC_DOCS_ID_REF = 7, DOC_CURRENTVERSION = "+ int_doc_currentversion +" WHERE DOC_ID = "+p_int_doc_id;
//		if (! prv_bln_addTransaction(userDoc, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//		str_query= "INSERT INTO TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES ( ";
//		str_query += p_int_doc_id+" , SYSDATE, 0,0,"+ int_doc_currentversion +" ,'Editing Allowed',7,7)";
//		if (! prv_bln_addTransaction(userDoc, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//
//		if(userDoc.pbl_bln_CommitTransaction())
//		{
//			System.out.println("CommitTransaction");
//			return true;
//		}
//		else if(userDoc.pbl_bln_RollbackTransaction())
//		{
//			System.out.println("RollbackTransaction");
//			return false;
//		}
//		else
//		{
//			System.out.println("RollbackTransaction failure");
//			return false;
//		}
//
//		//return true;
//}//end of prv_bln_prepareDataForAllowEdit()

private boolean prv_bln_prepareDataForAllowEdit(int p_int_doc_id)
{
		pbl_cls_CMDocument userDoc = new pbl_cls_CMDocument();
		String str_query = "";
		int int_doc_currentversion = 0;

		str_query = "SELECT DOC_CURRENTVERSION + 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id;
		try
		{
			userDoc.prt_vid_setQuery(str_query);
			int_doc_currentversion = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
		}catch(Exception e)
		{
			System.out.println("***** Error in getting DOC_CURRENTVERSION ");
			return false;
		}

		str_query = "SELECT * FROM TBL_MRDETAIL WHERE UMRD_DOC_ID_REF = "+ p_int_doc_id +" AND UMRD_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id +")";
		if (!userDoc.pbl_bln_addNewTable("TBL_MRDETAIL",str_query))
		{
			System.out.println("**** Error in adding TBL_MRDETAIL table");
			return false;
		}

		if (! userDoc.pbl_bln_StartTransaction())
		{
			System.out.println("Transaction not started.------>prv_bln_prepareDataForAllowEdit()");
			return false;
		}
		str_query = " INSERT INTO TBL_MRMASTER ( "
					+" UMRM_CONNCATEGORY, "
					+" UMRM_VERSION, "
					+" UMRM_DOC_ID_REF, "
					+" UMRM_NOOFMRRECORDS, "
					+" UMRM_MRRECORDSENTERED, "
					+" UMRM_NOOFEXCEPTIONS, "
					+" UMRM_TOTALUNITS ) "
					+" SELECT  "
					+" UMRM_CONNCATEGORY, "
					+  int_doc_currentversion + " , "
					+" UMRM_DOC_ID_REF, "
					+" UMRM_NOOFMRRECORDS, "
					+" UMRM_MRRECORDSENTERED, "
					+" UMRM_NOOFEXCEPTIONS, "
					+" UMRM_TOTALUNITS  "
					+" FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF = "+ p_int_doc_id
					+" AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id +" ) ";

		if (! prv_bln_addTransaction(userDoc, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		while (userDoc.pbl_bln_isNextRowAvailable("TBL_MRDETAIL"))
		{
//			int int_umrd_id = 0; convert from int to long
			long int_umrd_id = 0l;
			str_query = "SELECT UMRD_ID.NEXTVAL FROM DUAL";
//			userDoc.prt_vid_setQuery(str_query);
//			try
//			{
//				int_umrd_id = Long.parseLong(userDoc.pbl_bln_executeQuery(1));
//			}catch(Exception e)
//			{
//				System.out.println("***** Error in getting UMRD_ID.NEXTVAL ");
//				return false;
//			}

			try {
				ResultSet rs = pbl_cls_DBChecks.pbl_stc_rst_executeQuery(str_query);
				if(rs.next())
				{
					int_umrd_id = rs.getLong(1);

				}
				rs.getStatement().close(); // iDempiere: frees the pooled connection (Compiere left it to the GC)
			} catch (Exception e1) {

				System.out.println("Exception @ Submit DCO ()....");
				e1.printStackTrace();
			}




			str_query = "INSERT INTO TBL_MRDETAIL ( "
						+" UMRD_ID, "
						+" UMRD_CUST_ID_REF, "
						+" UMRD_CONSUMERNO, "
						+" UMRD_TOTALNOOFSETS, "
						+" UMRD_UNITSTOBEBILLED, "
						+" UMRD_REMARKS, "
						+" UMRD_TRF_ID_REF, "
						+" UMRD_LOAD, "
						+" UMRD_CUSTOMERSTATUS, "
						+" UMRD_DOC_ID_REF, "
						+" UMRD_VERSION "
						+" ) "
						+" VALUES( "
						+ int_umrd_id + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUST_ID_REF") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CONSUMERNO") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TOTALNOOFSETS") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_UNITSTOBEBILLED") + " , "
						+ "'"+userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_REMARKS") + "' , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_TRF_ID_REF") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_LOAD") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_CUSTOMERSTATUS") + " , "
						+ userDoc.pbl_str_getData("TBL_MRDETAIL", "UMRD_DOC_ID_REF") + " , "
						+  int_doc_currentversion + " )";

				if (! prv_bln_addTransaction(userDoc, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}


				str_query = " INSERT INTO TBL_MRMETERDETAIL ( "
						+" UMRMD_ID, "
						+" UMRMD_SETNO, "
						+" UMRMD_METERCATEGORY, "
						+" UMRMD_PRESENTREADING, "
						+" UMRMD_METERSTATUS, "
						+" UMRMD_RESETNO, "
						+" UMRMD_UNITSADJUSTED, "
						+" UMRMD_UNITSADVANCED, "
						+" UMRMD_MULTIPLYINGFACTOR, "
						+" UMRMD_CONSUMPTIONCODE, "
						+" UMRMD_UMRD_ID_REF, "
						+" UMRMD_UNITSADJUSTMENTREASON, "
						+" UMRMD_F_ID_REF, "
						+" UMRMD_UNITSTOBEBILLED, "
						+" UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE,UMRMD_LOCKTIMEREAD,UMRMD_DEFECTIVEAGE, UMRMD_PREVIOUS_RESETNO,UMRMD_RECORD_LOCKED) "
						+" SELECT  "
						+" UMRMD_ID.NEXTVAL, "
						+" UMRMD_SETNO, "
						+" UMRMD_METERCATEGORY, "
						+" UMRMD_PRESENTREADING, "
						+" UMRMD_METERSTATUS, "
						+" UMRMD_RESETNO, "
						+" UMRMD_UNITSADJUSTED, "
						+" UMRMD_UNITSADVANCED, "
						+" UMRMD_MULTIPLYINGFACTOR, "
						+" UMRMD_CONSUMPTIONCODE, "
						+  int_umrd_id+ " , "
						+" UMRMD_UNITSADJUSTMENTREASON, "
						+" UMRMD_F_ID_REF, "
						+" UMRMD_UNITSTOBEBILLED, "
						+" UMRMD_CMD_METER_ID_REF,UMRMD_ISOVERLOOKED,UMRMD_PREVIOUSREADING,UMRMD_PREVOUSMETERSTATUS,UMRMD_METERNUBER,UMRMD_VOLTSPHASEWIRES,UMRMD_CORRESPONDINGMONTHUNITS,UMRMD_PREVIOUSMONTHUNITS,UMRMD_METERRANGE,UMRMD_LOCKTIMEREAD,UMRMD_DEFECTIVEAGE,UMRMD_PREVIOUS_RESETNO,UMRMD_RECORD_LOCKED "
						+" FROM TBL_MRMETERDETAIL  WHERE UMRMD_UMRD_ID_REF = "+ userDoc.pbl_str_getData_str("TBL_MRDETAIL", "UMRD_ID");
				

				if (! prv_bln_addTransaction(userDoc, str_query))
				{
					System.out.println("******** Error in qury = "+ str_query);
					return false;
				}


		}// end of while
		str_query = "SELECT DOC_DOCS_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+ p_int_doc_id;
		try
		{
			userDoc.prt_vid_setQuery(str_query);
			if(Integer.parseInt(userDoc.pbl_bln_executeQuery(1)) != 3)
			{
				userDoc.pbl_bln_RollbackTransaction();
				System.out.println("RollbackTransaction");
				return false;
			}

		}catch(Exception e)
		{
			System.out.println("***** Error in getting DOC_DOCS_ID_REF ");
			userDoc.pbl_bln_RollbackTransaction();
			return false;
		}

		str_query = "UPDATE TBL_DOC_INDEX SET DOC_DOCS_ID_REF = 7, DOC_CURRENTVERSION = "+ int_doc_currentversion +" WHERE DOC_ID = "+p_int_doc_id;
		if (! prv_bln_addTransaction(userDoc, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		str_query= "INSERT INTO TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES ( ";
		str_query += p_int_doc_id+" , SYSDATE, "+ m_int_UserID +","+m_int_OU_ID+","+ int_doc_currentversion +" ,'Editing Allowed',7,7)";
		if (! prv_bln_addTransaction(userDoc, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		if(userDoc.pbl_bln_CommitTransaction())
		{
			System.out.println("CommitTransaction");
			return true;
		}
		else if(userDoc.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}

		//return true;
}//end of prv_bln_prepareDataForAllowEdit()

public boolean pbl_bln_allowMREditing2(pbl_cls_CMDocument p_doc_userData)
{
	int int_doc_id,int_doc_status;

	String str_query="";

	int_doc_id = prv_int_getDocumentID("mr_vd_tab1");

	if (int_doc_id==-1)
		return false;

	str_query="select doc_docs_id_ref from  tbl_doc_index where doc_id = "+int_doc_id;

	p_doc_userData.prt_vid_setQuery(str_query);
	try
	{
		int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("pbl_vid_allowMREditing2()---->Invalid Status of Document id : "+ int_doc_id);
		return  false;
	}
	if (int_doc_status==3 || int_doc_status==6)
	{

		if(prv_bln_prepareDataForAllowEdit(int_doc_id))
			return true;
		else
			return false;
//		if (! p_doc_userData.pbl_bln_StartTransaction())
//		{
//			System.out.println("Transaction not started.------>pbl_vid_allowMREditing2()");
//			return false;
//		}
//
//		str_query = "update tbl_doc_index set doc_docs_id_ref = 7 where doc_id = "+int_doc_id;
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//		str_query= "insert into tbl_doc_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values ( ";
//		str_query += int_doc_id+" , sysdate, 0,0,(select max(DOCH_VERSION)  from tbl_doc_history where DOCH_DOC_ID_REF =  "+int_doc_id+" ),'Editing Allowed',7,7)";
//		if (! prv_bln_addTransaction(p_doc_userData, str_query))
//		{
//			System.out.println("******** Error in qury = "+ str_query);
//			return false;
//		}
//		if(p_doc_userData.pbl_bln_CommitTransaction())
//		{
//			System.out.println("CommitTransaction");
//			return true;
//		}
//		else if(p_doc_userData.pbl_bln_RollbackTransaction())
//		{
//			System.out.println("RollbackTransaction");
//			return false;
//		}
//		else
//		{
//			System.out.println("RollbackTransaction failure");
//			return false;
//		}


	}
	else
	{
		System.out.println("Document current status is not valid for editing allowed");
		return false;
	}





}//end of pbl_vid_allowMREditing2

public void pbl_vid_generateMRPreEnterSoftCopy(String p_str_path, pbl_cls_CMDocument p_doc_prevDocument)
{

}//end of pbl_vid_generateMRPreEnterSoftCopy()

public void pbl_vid_importMRPreEnterSoftCopy(String p_str_path, pbl_cls_CMDocument p_doc_prevDocument)
{

}//end of pbl_vid_importMRPreEnterSoftCopy()

public void pbl_vid_printMRPreEnter(pbl_cls_CMDocument p_doc_prevDocument)
{

}//end of pbl_vid_printMRPreEnter()

public void pbl_vid_updateHistory(pbl_cls_CMDocument p_doc_prevDocument)
{

}//end of pbl_vid_updateHistory()
/* iDempiere: method body from the decompiled Compiere.jar (03 Aug 2026): also Cust Type, MDI and DG Capacity of the keypunch rows */
private boolean prv_bln_ViewDetail_KeyPunch(pbl_cls_CMDocument p_doc_userData, String p_str_tab1, String p_str_tab2, String p_str_tab4, String p_str_tab3) {
      int int_doc_id = -1;
      int int_doc_status = 0;
      int int_doc_type = 0;
      int int_batch_no = -1;
      int int_subdiv = -1;
      int billcyc_id_ref = 0;
      String str_doc_type = "";

      while(p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2")) {
         if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED") && (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0) == 'y' || p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0) == 'Y')) {
            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO")) {
               int_batch_no = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "BATCHNO"));
            } else {
               int_batch_no = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV")) {
               int_subdiv = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "SUBDIV"));
            } else {
               int_subdiv = -1;
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE")) {
               str_doc_type = p_doc_userData.pbl_str_getData("mr_cp_tab2", "TYPE");
            } else {
               str_doc_type = "";
            }

            if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID")) {
               int_doc_id = Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2", "DOC_ID"));
            } else {
               int_doc_id = -1;
            }
            break;
         }
      }

      if (int_batch_no == -1 && int_subdiv == -1) {
         System.out.println("prv_bln_ViewDetail_KeyPunch()----> No row is selected in mr_cp_tab2");
         return false;
      } else {
         try {
            String str_query = "select doc_docs_id_ref, doc_doct_id_ref,doc_billcyc_id_ref from  tbl_doc_index where doc_id = " + int_doc_id;
            p_doc_userData.prt_vid_setQuery(str_query);

            try {
               int_doc_status = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
            } catch (Exception var37) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               int_doc_type = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
            } catch (Exception var36) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            try {
               billcyc_id_ref = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
            } catch (Exception var35) {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
               return false;
            }

            System.out.println(str_query);
            str_query = "select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id=" + int_doc_id + ") ";
            p_doc_userData.prt_vid_setQuery(str_query);
            String billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
            if (billing_cycle == "") {
               System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
               return false;
            } else {
               int int_records = 0;
               int int_records_entered = 0;
               int int_exp = 0;
               int int_total_units_exp = 0;
               int int_total_kvarh = 0;
               int int_total_mdi = 0;
               int int_total_units = 0;
               str_query = "SELECT UMRM_NOOFMRRECORDS,UMRM_MRRECORDSENTERED,UMRM_NOOFEXCEPTIONS,UMRM_TOTALUNITS,NVL(UMRM_TOTALMDI ,0) UMRM_TOTALMDI, NVL(UMRM_TOTALKVARH ,0) UMRM_TOTALKVARH,NVL(UMRM_TOTALUNITS_EXP,0) UMRM_TOTALUNITS_EXP FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF=" + int_doc_id + " AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = " + int_doc_id + ") ";
               p_doc_userData.prt_vid_setQuery(str_query);

               try {
                  int_records = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
               } catch (Exception var34) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_records_entered = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
               } catch (Exception var33) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_exp = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
               } catch (Exception var32) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_units = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(4));
               } catch (Exception var31) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_mdi = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(5));
               } catch (Exception var30) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_kvarh = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(6));
               } catch (Exception var29) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               try {
                  int_total_units_exp = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(7));
               } catch (Exception var28) {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo=" + int_batch_no + " and int_subdiv=" + int_subdiv + " and str_doc_type =" + str_doc_type + " not exist");
                  return false;
               }

               str_query = "select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id=" + int_doc_id + ") ";
               p_doc_userData.prt_vid_setQuery(str_query);
               billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
               if (billing_cycle == "") {
                  System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
                  return false;
               } else {
                  int int_tab1_id = 0;
                  if (p_str_tab1.equalsIgnoreCase("MR_VD_TAB1")) {
                     p_doc_userData.prt_vid_setQuery("SELECT MR_VD_TAB1_ID.NEXTVAL FROM DUAL");

                     try {
                        this.m_int_parentLink = int_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
                     } catch (Exception var27) {
                        System.out.println("**** Error in getting MR_VD_TAB1_ID sequence nexval ");
                        return false;
                     }
                  } else {
                     p_doc_userData.prt_vid_setQuery("SELECT MR_K_TAB1_ID.NEXTVAL FROM DUAL");

                     try {
                        this.m_int_parentLink = int_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
                     } catch (Exception var26) {
                        System.out.println("**** Error in getting MR_K_TAB1_ID sequence nexval ");
                        return false;
                     }
                  }

                  str_query = "delete from  " + p_str_tab2 + " where " + p_str_tab1 + "_ID = " + int_tab1_id;
                  p_doc_userData.prt_vid_setQuery(str_query);
                  if (!p_doc_userData.pbl_bln_executeQuery()) {
                     return false;
                  } else {
                     str_query = "delete from " + p_str_tab4 + " where " + p_str_tab1 + "_ID = " + int_tab1_id;
                     p_doc_userData.prt_vid_setQuery(str_query);
                     if (!p_doc_userData.pbl_bln_executeQuery()) {
                        return false;
                     } else {
                        str_query = "delete from " + p_str_tab3 + " where " + p_str_tab1 + "_ID = " + int_tab1_id;
                        p_doc_userData.prt_vid_setQuery(str_query);
                        if (!p_doc_userData.pbl_bln_executeQuery()) {
                           return false;
                        } else {
                           if (p_str_tab3.equalsIgnoreCase("MR_VD_TAB3")) {
                              str_query = "insert into  " + p_str_tab3 + " ( MR_VD_TAB1_ID,SHOW_EXCEPTIONS_ONLY, FINALIZE_MR, ALLOW_EDIT, PRINT,  MR_VD_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID ) ";
                              str_query = str_query + "values(" + int_tab1_id + ",'N', (CASE WHEN " + int_doc_status + "= 3 THEN 'Y' ELSE 'N' END),(CASE WHEN " + int_doc_status + "= 3 THEN 'Y' ELSE 'N' END),'',MR_VD_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0)";
                           } else {
                              str_query = "insert into  " + p_str_tab3 + " (MR_K_TAB1_ID, SHOW_EXCEPTIONS_ONLY, SUBMIT, SAVE, PRINT, RECONCILE, MR_K_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID, IMPORT ) ";
                              str_query = str_query + "values(" + int_tab1_id + ",'N', '','','','',MR_K_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0," + " 'N' )";
                           }

                           p_doc_userData.prt_vid_setQuery(str_query);
                           if (!p_doc_userData.pbl_bln_executeQuery()) {
                              return false;
                           } else {
                              str_query = "insert into  " + p_str_tab1 + " ( BILLING_CYCLE, BATCHNO, SUBDIV , TYPE, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,NO_OF_RECORDS,RECORDS_ENTERED,NO_OF_EXCEPTIONS,TOTAL_UNITS,TOTAL_UNITS_EXP,TOTAL_MDI,TOTAL_KVARH, DOC_ID, " + p_str_tab1 + "_ID,ACR_DOC_ID_REF) ";
                              str_query = str_query + "values(to_char(to_date('" + billing_cycle + "','yyyy-mm-dd'),'Month yyyy')," + int_batch_no + ", " + int_subdiv + ",'" + str_doc_type + "','Y',sysdate,0,sysdate,0,0,0," + int_records + "," + int_records_entered + "," + int_exp + "," + int_total_units + ", " + int_total_units_exp + ", " + int_total_mdi + ", " + int_total_kvarh + ", " + int_doc_id + ", " + int_tab1_id + "," + int_doc_id + ")";
                              p_doc_userData.prt_vid_setQuery(str_query);
                              if (!p_doc_userData.pbl_bln_executeQuery()) {
                                 return false;
                              } else {
                                 String str_query1 = "";
                                 if (int_doc_type != 4 && int_doc_type != 105) {
                                    if (p_str_tab2.equalsIgnoreCase("MR_MDI_K_TAB4")) {
                                       System.out.println("****************  1 ");
                                       str_query = " \n   \n  insert into " + p_str_tab4 + " (" + p_str_tab1 + "_id, \n " + "ISOVERLOOKED," + "PREV_RESETNO," + "METER_CAT," + "RESETNO, \n " + "FEEDER," + "TARIFF," + "SANC_LOAD," + "CUSTOMER_ID," + "REF_NO," + "MF,METER_SEQ," + "METER_RANGE," + "PRE_METER_STATUS, \n " + "PRE_METER_READING," + "CORRES_MONTH_UNITS, \n " + "ISACTIVE," + "CREATED," + "CREATEDBY, \n " + "UPDATED," + "UPDATEDBY," + "AD_CLIENT_ID," + "AD_ORG_ID," + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED," + "UNITS_TOBE_BILLED," + p_str_tab4 + "_id," + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS , CUSTOMER_TYPE) \n ";
                                       str_query = str_query + " \n  \n  select  " + int_tab1_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, \n " + " NVL(UMRMD_PREVIOUS_RESETNO,0)," + " case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n " + " UMRMD_RESETNO," + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " cust_load," + " cust_id," + " (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR, \n " + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange," + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status," + " UMRMD_PREVIOUSREADING, " + " UMRMD_CORRESPONDINGMONTHUNITS," + " CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END," + " umrmd_presentreading," + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED," + " umrmd_id," + " UMRD_CUSTOMERSTATUS," + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS  ," + " CASE WHEN NVL(CUST_ISAMR,0) = 1 then 'AMI'   WHEN NVL(CUST_ISAMR,0) = 2 THEN 'MDM' WHEN NVL(CUST_ISAMR,0) = 3 THEN 'Mute MDM' ELSE NULL END AS CUST_TYPE \n  ";
                                       str_query = str_query + " from  tbl_md_customers ";
                                       str_query = str_query + " ";
                                       str_query = str_query + " inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no = " + int_batch_no + "  \n ";
                                       str_query = str_query + " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_code = " + int_subdiv + " \n  ";
                                       str_query = str_query + " inner join tbl_mrdetail on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " + int_doc_id + " \n  inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref inner join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION ";
                                       str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on UMRMD_F_ID_REF = f_id ";
                                       if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)")) {
                                          str_query = str_query + " Where cust_connectiontype = 2";
                                          str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)";
                                       } else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)")) {
                                          str_query = str_query + " Where cust_connectiontype='3'";
                                          str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)  \n  ";
                                       }
                                    } else {
                                       str_query = "insert into " + p_str_tab4 + " (" + p_str_tab1 + "_id,\n" + "ISOVERLOOKED, \n " + "PREV_RESETNO, \n " + "METER_CAT," + "RESETNO," + "FEEDER, \n " + "TARIFF," + "SANC_LOAD," + "CUSTOMER_ID, \n " + "REF_NO," + "MF,METER_SEQ, \n " + "METER_RANGE," + "PRE_METER_STATUS," + "PRE_METER_READING, \n " + "CORRES_MONTH_UNITS," + "ISACTIVE," + "CREATED," + "CREATEDBY, \n " + "UPDATED," + "UPDATEDBY," + "AD_CLIENT_ID, \n " + "AD_ORG_ID," + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED, \n " + "UNITS_TOBE_BILLED," + p_str_tab4 + "_id," + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS , CUSTOMER_TYPE) \n ";
                                       str_query = str_query + " select  " + int_tab1_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END," + " NVL(UMRMD_PREVIOUS_RESETNO,0)," + " case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n " + " UMRMD_RESETNO," + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " UMRD_LOAD," + " UMRD_CUST_ID_REF," + " (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR," + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange, \n " + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status," + " UMRMD_PREVIOUSREADING, " + " UMRMD_CORRESPONDINGMONTHUNITS," + " CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n " + " umrmd_presentreading,  \n " + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED," + " umrmd_id," + " UMRD_CUSTOMERSTATUS," + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS   ," + " CASE WHEN NVL(CUST_ISAMR,0) = 1 then 'AMI'   WHEN NVL(CUST_ISAMR,0) = 2 THEN 'MDM' WHEN NVL(CUST_ISAMR,0) = 3 THEN 'Mute MDM' ELSE NULL END AS CUST_TYPE \n  ";
                                       str_query = str_query + " from  tbl_doc_index  \n ";
                                       str_query = str_query + " INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0  \n ";
                                       str_query = str_query + " inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref  \n ";
                                       str_query = str_query + " inner join tbl_mrdetail on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  INNER JOIN TBL_MD_CUSTOMERS on umrd_cust_id_ref = cust_id  \n  inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref  \n  ";
                                       str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n  ";
                                       str_query = str_query + " Where DOC_ID = " + int_doc_id;
                                       str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n  ";
                                    }
                                 } else if (p_str_tab2.equalsIgnoreCase("MR_K_TAB2")) {
                                    if ((int_batch_no == 1 || int_batch_no == 2 || int_batch_no == 3) && billcyc_id_ref == 108) {
                                       str_query = " \n \n \n insert into " + p_str_tab2 + " (" + p_str_tab1 + "_id," + "ISOVERLOOKED, \n" + "FEDER," + "TARIF," + "SANC_LOAD," + "CUSTOMER_ID," + "REF_NO," + "MF," + "METER_SEQ," + "METER_RANGE," + "PRE_METER_STATUS," + "PRE_METER_READING," + "CORRES_MONTH_UNITS," + "ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID," + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED," + "UNITS_TOBE_BILLED," + p_str_tab2 + "_id," + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD,PRV_SNAP_DATE,PRS_SNAP_DATE,CAL_MONTH_DAYS,SNAP_DAYS) ";
                                       str_query = str_query + " select  " + int_tab1_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ," + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " UMRD_LOAD," + " UMRD_CUST_ID_REF," + " (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0))," + " UMRMD_MULTIPLYINGFACTOR," + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange," + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status," + " UMRMD_PREVIOUSREADING, " + " UMRMD_CORRESPONDINGMONTHUNITS, " + " CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0," + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END," + " umrmd_presentreading," + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED," + " umrmd_id," + " UMRD_CUSTOMERSTATUS," + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD,CASE WHEN TRF_CODE = 1 THEN PRV_LL.UMRLL_PRORATE_SNAP_DATE END,CASE WHEN TRF_CODE = 1 THEN PRS_LL.UMRLL_PRORATE_SNAP_DATE END,CAL_MONTH_DAYS,DAYSBETWEEN(CASE WHEN TRF_CODE = 1 THEN PRS_LL.UMRLL_PRORATE_SNAP_DATE END,CASE WHEN TRF_CODE = 1 THEN PRV_LL.UMRLL_PRORATE_SNAP_DATE END) \n  ";
                                       str_query = str_query + " from  tbl_doc_index ";
                                       str_query = str_query + " INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 \n ";
                                       str_query = str_query + " inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref ";
                                       str_query = str_query + " inner join tbl_mrdetail on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n  inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref \n ";
                                       str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE PRS_LL ON PRS_LL.UMRLL_DOC_ID_REF=DOC_ID AND PRS_LL.UMRLL_CUST_ID_REF=CUST_ID  \n ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE PRV_LL ON PRV_LL.UMRLL_BILLCYC_ID_REF=DOC_BILLCYC_ID_REF-1 AND PRV_LL.UMRLL_CUST_ID_REF=CUST_ID  \n ";
                                       str_query = str_query + " Where DOC_ID = " + int_doc_id;
                                       str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n \n \n";
                                       System.out.println(1);
                                    } else {
                                       System.out.println(2);
                                       str_query = "insert into " + p_str_tab2 + " (" + p_str_tab1 + "_id, \n " + "ISOVERLOOKED," + "FEDER," + "TARIF," + "SANC_LOAD," + "CUSTOMER_ID,\n " + "REF_NO," + "MF," + "METER_SEQ," + "METER_RANGE," + "PRE_METER_STATUS," + "PRE_METER_READING," + "CORRES_MONTH_UNITS,\n " + "ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID," + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED," + "UNITS_TOBE_BILLED," + p_str_tab2 + "_id,\n " + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD , ERR_DISC,PRV_SNAP_DATE,PRS_SNAP_DATE,CAL_MONTH_DAYS,SNAP_DAYS  ,Customer_type,MDI,DGCAPACITY) ";
                                       str_query = str_query + " select  " + int_tab1_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ,\n " + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " cust_load," + " cust_id," + " (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR," + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange," + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status,\n " + " UMRMD_PREVIOUSREADING, " + " UMRMD_CORRESPONDINGMONTHUNITS, \n  " + " CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' \n  ELSE 'Y' END,sysdate,0,sysdate,0,0,0,\n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END," + " umrmd_presentreading, \n " + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED,\n " + " umrmd_id," + " UMRD_CUSTOMERSTATUS,\n " + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD , UMRMD_UNITSADJUSTMENTREASON,CASE WHEN TRF_CODE = 1 THEN PRV_LL.UMRLL_PRORATE_SNAP_DATE END,CASE WHEN TRF_CODE = 1 THEN  TO_DATE(LPAD(PRS_LL.UMRLL_SNAP_DATE,8,0),'DDMMYYYY') END, CASE WHEN TRF_CODE = 1 THEN (SELECT TO_CHAR(LAST_DAY(BILLCYC_MONTH),'DD') FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ID=DOC_BILLCYC_ID_REF-1) END CAL_MONTH_DAYS,DAYSBETWEEN(CASE WHEN TRF_CODE = 1 THEN PRS_LL.UMRLL_PRORATE_SNAP_DATE END,CASE WHEN TRF_CODE = 1 THEN PRV_LL.UMRLL_PRORATE_SNAP_DATE END)  , " + " CASE WHEN NVL(CUST_ISAMR,0) = 1 then 'AMI'   WHEN NVL(CUST_ISAMR,0) = 2 THEN 'MDM' WHEN NVL(CUST_ISAMR,0) = 3 THEN 'Mute MDM' ELSE NULL END AS CUST_TYPE,TGM_MDI_PRS_READING,NMD_SANCTION_DG_CAPACITY ";
                                       str_query = str_query + " from  tbl_md_customers ";
                                       str_query = str_query + " inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no = " + int_batch_no + " \n  ";
                                       str_query = str_query + " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_code  = " + int_subdiv + " \n ";
                                       str_query = str_query + " inner join tbl_mrdetail on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " + int_doc_id + " \n  inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref \n   inner join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  \n  ";
                                       str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n  ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE PRS_LL ON PRS_LL.UMRLL_DOC_ID_REF=DOC_ID AND PRS_LL.UMRLL_CUST_ID_REF=CUST_ID  \n ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_MRLATITUDE_LONGITUDE PRV_LL ON PRV_LL.UMRLL_BILLCYC_ID_REF=DOC_BILLCYC_ID_REF-1 AND PRV_LL.UMRLL_CUST_ID_REF=CUST_ID  \n ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_GENERAL_MDI ON TGM_DOC_ID_REF=" + int_doc_id + " AND TGM_CUST_ID_REF=CUST_ID AND TGM_SETNO = UMRMD_SETNO  \n ";
                                       str_query = str_query + " LEFT OUTER JOIN TBL_MD_NMADVANCEUNITS ON NMD_CUST_ID_REF=CUST_ID \n ";
                                       str_query = str_query + " Where cust_connectiontype=1  \n ";
                                       str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9) \n  ";
                                    }
                                 } else {
                                    System.out.println("****************  1 ");
                                    System.out.println(3);
                                    str_query = "insert into " + p_str_tab2 + " (" + p_str_tab1 + "_id, \n " + "ISOVERLOOKED," + "FEDER," + "TARIF," + "SANC_LOAD, \n  " + "CUSTOMER_ID," + "REF_NO," + "MF," + "METER_SEQ," + "METER_RANGE, \n " + "PRE_METER_STATUS," + "PRE_METER_READING," + "CORRES_MONTH_UNITS, \n " + "ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n " + "METER_STATUS," + "PRES_MR," + "UNITS_ADVANCED, \n " + "UNITS_TOBE_BILLED," + p_str_tab2 + "_id, \n " + "CUST_STATUS," + "REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD) \n ";
                                    str_query = str_query + " select  " + int_tab1_id + "," + " CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ,\n " + " LPAD(f_code,6,0)," + " LPAD(trf_code,2,0)," + " UMRD_LOAD," + " UMRD_CUST_ID_REF," + " (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), \n " + " UMRMD_MULTIPLYINGFACTOR," + " UMRMD_SETNO," + " UMRMD_METERRANGE as meterRange, \n " + " UMRMD_PREVOUSMETERSTATUS as prev_meter_status," + " UMRMD_PREVIOUSREADING, \n " + " UMRMD_CORRESPONDINGMONTHUNITS, " + " CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0,\n " + " CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n " + " umrmd_presentreading," + " umrmd_unitsadvanced," + " UMRMD_UNITSTOBEBILLED, \n " + " umrmd_id," + " UMRD_CUSTOMERSTATUS," + p_str_tab2.toUpperCase() + "_ID.NEXTVAL,0 CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD  \n  ";
                                    str_query = str_query + " from  tbl_doc_index ";
                                    str_query = str_query + " INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 \n  ";
                                    str_query = str_query + " inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref ";
                                    str_query = str_query + " inner join tbl_mrdetail on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  \n  inner join tbl_mrmeterdetail on umrd_id=umrmd_umrd_id_ref \n  ";
                                    str_query = str_query + " inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref \n  inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id  ";
                                    str_query = str_query + " \n  Where DOC_ID = " + int_doc_id;
                                    str_query = str_query + " and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n ";
                                 }

                                 System.out.println("query of insertion is ...  \n \n \n  \n \n  \n \n  \n \n " + str_query + " \n \n  \n \n  \n \n  \n \n");
                                 p_doc_userData.prt_vid_setQuery(str_query);
                                 if (!p_doc_userData.pbl_bln_executeQuery()) {
                                    return false;
                                 } else {
                                    pbl_cls_CMDocument doc_userData1 = new pbl_cls_CMDocument();
                                    String tab_val = p_str_tab2;
                                    str_query = "select umrmd_id,TO_STRING(CAST(COLLECT(UMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors,TO_VSTRING(CAST(COLLECT(UMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC  from tbl_mrdetail  inner join tbl_doc_index on doc_id = umrd_doc_id_ref AND umrd_version = doc_currentversion  inner join tbl_mrmeterdetail on  UMRMD_UMRD_ID_REF =umrd_id   inner join tbl_mrerrors on UMRE_UMRMD_ID_REF = umrmd_id where  doc_id = " + int_doc_id + " group by umrmd_id ";
                                    doc_userData1.pbl_bln_addNewTable("TErrors", str_query);

                                    while(doc_userData1.pbl_bln_isNextRowAvailable("TErrors")) {
                                       if (!str_doc_type.trim().equalsIgnoreCase("General")) {
                                          tab_val = p_str_tab4;
                                       }

                                       str_query = "update " + tab_val + " set EXCEPTIONS = '" + doc_userData1.pbl_str_getData("TErrors", "Errors") + "', ERR_DISC = '" + doc_userData1.pbl_str_getData("TErrors", "ERR_DESC") + "'  where " + tab_val + "_ID =" + doc_userData1.pbl_str_getData_str("TErrors", "umrmd_id") + " and " + p_str_tab1 + "_id = " + int_tab1_id;
                                       p_doc_userData.prt_vid_setQuery(str_query);
                                       if (!p_doc_userData.pbl_bln_executeQuery()) {
                                          return false;
                                       }
                                    }

                                    if (p_str_tab1.equalsIgnoreCase("MR_VD_TAB1")) {
                                       if (int_doc_status != 3) {
                                          str_query = "update mr_vd_tab3 set isselected='N'";
                                          p_doc_userData.prt_vid_setQuery(str_query);
                                          if (!p_doc_userData.pbl_bln_executeQuery()) {
                                             return false;
                                          }
                                       } else {
                                          str_query = "update mr_vd_tab3 set isselected='Y'";
                                          p_doc_userData.prt_vid_setQuery(str_query);
                                          if (!p_doc_userData.pbl_bln_executeQuery()) {
                                             return false;
                                          }
                                       }
                                    }

                                    return true;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception e) {
            System.out.println("Error in DB connection in ********** prv_bln_ViewDetail_KeyPunch()\n");
            e.printStackTrace();
            return false;
         }
      }
   }


private boolean prv_bln_ViewDetail_KeyPunch_arc(pbl_cls_CMDocument p_doc_userData,String p_str_tab1,String p_str_tab2,String p_str_tab4, String p_str_tab3)
{
	int int_doc_id=-1;
	int int_doc_status=0, int_doc_type=0;
	int int_batch_no=-1,int_subdiv=-1,billcyc_id_ref=0 ;
	String str_doc_type="",str_query,billing_cycle;
String str_arc_txt = "";


	while (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
	{

		if(p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED"))
		if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
		{
			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO"))
				int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","BATCHNO"));
			else int_batch_no = -1;

			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV"))
				int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","SUBDIV"));
			else int_subdiv = -1;

			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE"))
				str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab2","TYPE");
			else str_doc_type = "";
			if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "DOC_ID"))
				int_doc_id=Integer.parseInt(p_doc_userData.pbl_str_getData("mr_cp_tab2","DOC_ID"));
			else int_doc_id = -1;

			break;
		}
	}
	if (int_batch_no==-1 && int_subdiv==-1)
	{
		System.out.println("prv_bln_ViewDetail_KeyPunch()----> No row is selected in mr_cp_tab2");
		return false;
	}
	try
	{
		str_query="select doc_docs_id_ref, doc_doct_id_ref,doc_billcyc_id_ref from  tbl_doc_index where doc_id = "+ int_doc_id;
		p_doc_userData.prt_vid_setQuery(str_query);
		try
		{
			int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
        try
		{
			int_doc_type= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			billcyc_id_ref= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}

    if (billcyc_id_ref < 129 ){
	  str_arc_txt = "_arc";
	}
		System.out.println(str_query);
		str_query="select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id="+int_doc_id+") ";
		p_doc_userData.prt_vid_setQuery(str_query);
		billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
		if(billing_cycle=="")
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
			return false;
		}
		int int_records=0,int_records_entered=0,int_exp=0,int_total_units=0,int_total_units_exp=0, int_total_kvarh, int_total_mdi;
		str_query="SELECT UMRM_NOOFMRRECORDS,UMRM_MRRECORDSENTERED,UMRM_NOOFEXCEPTIONS,UMRM_TOTALUNITS, NVL(UMRM_TOTALMDI ,0) UMRM_TOTALMDI, NVL(UMRM_TOTALKVARH ,0) UMRM_TOTALKVARH,NVL(UMRM_TOTALUNITS_EXP,0) UMRM_TOTALUNITS_EXP FROM TBL_MRMASTER WHERE UMRM_DOC_ID_REF="+int_doc_id + " AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = "+int_doc_id + ") ";
		p_doc_userData.prt_vid_setQuery(str_query);
		try
		{
			int_records = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			int_records_entered=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(2));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			int_exp=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(3));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			int_total_units=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(4));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}

		try
		{
			int_total_mdi =Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(5));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			int_total_kvarh =Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(6));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		try
		{
			int_total_units_exp=Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(7));
		}
		catch(Exception e)
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");
			return false;
		}
		str_query="select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id="+int_doc_id+") ";
		p_doc_userData.prt_vid_setQuery(str_query);
		billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
		if(billing_cycle=="")
		{
			System.out.println("prv_bln_ViewDetail_KeyPunch()---->current month date not exist");
			return false;
		}
		int int_tab1_id = 0;
		if (p_str_tab1.equalsIgnoreCase("MR_VD_TAB1"))
		{
			p_doc_userData.prt_vid_setQuery("SELECT MR_VD_TAB1_ID.NEXTVAL FROM DUAL");
			try
			{
				m_int_parentLink = int_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("**** Error in getting MR_VD_TAB1_ID sequence nexval ");
				return false;
			}
		}
		else
		{
			p_doc_userData.prt_vid_setQuery("SELECT MR_K_TAB1_ID.NEXTVAL FROM DUAL");
			try
			{
				m_int_parentLink = int_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				System.out.println("**** Error in getting MR_K_TAB1_ID sequence nexval ");
				return false;
			}
		}

		str_query="delete from  "+p_str_tab2+" where "+p_str_tab1+"_ID = "+int_tab1_id;
		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;


		str_query="delete from "+p_str_tab4+" where "+p_str_tab1+"_ID = "+int_tab1_id;
		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;

		str_query="delete from "+p_str_tab3+" where "+p_str_tab1+"_ID = "+int_tab1_id;

		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;

		if (p_str_tab3.equalsIgnoreCase("MR_VD_TAB3"))
		{
			str_query="insert into  "+p_str_tab3+" ( MR_VD_TAB1_ID,SHOW_EXCEPTIONS_ONLY, FINALIZE_MR, ALLOW_EDIT, PRINT,  MR_VD_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID ) ";
			str_query+="values("+ int_tab1_id +",'N', (CASE WHEN "+ int_doc_status +"= 3 THEN 'Y' ELSE 'N' END),(CASE WHEN "+ int_doc_status +"= 3 THEN 'Y' ELSE 'N' END),'',MR_VD_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0)";
		}
		else
		{
			str_query="insert into  "+p_str_tab3+" (MR_K_TAB1_ID, SHOW_EXCEPTIONS_ONLY, SUBMIT, SAVE, PRINT, RECONCILE, MR_K_TAB3_ID, ISACTIVE ,  CREATED,  CREATEDBY,  UPDATED,  UPDATEDBY,  AD_CLIENT_ID,  AD_ORG_ID, IMPORT ) ";
			str_query+="values("+ int_tab1_id +",'N', '','','','',MR_K_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0, CASE WHEN "+int_subdiv+"=11211 AND "+ int_doc_status +"=17 THEN 'Y' ELSE 'N' END)";
		}
		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;

		str_query="insert into  "+p_str_tab1+" ( BILLING_CYCLE, BATCHNO, SUBDIV , TYPE, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,NO_OF_RECORDS,RECORDS_ENTERED,NO_OF_EXCEPTIONS,TOTAL_UNITS,TOTAL_UNITS_EXP,TOTAL_MDI,TOTAL_KVARH, DOC_ID, "+ p_str_tab1 +"_ID,ACR_DOC_ID_REF) ";
		str_query+="values(to_char(to_date('"+billing_cycle+"','yyyy-mm-dd'),'Month yyyy'),"+int_batch_no+", "+int_subdiv+",'"+ str_doc_type +"','Y',sysdate,0,sysdate,0,0,0,"+int_records+","+int_records_entered+","+int_exp+","+int_total_units+","+int_total_units_exp+", "+ int_total_mdi+", "+ int_total_kvarh+", "+ int_doc_id +", "+ int_tab1_id +","+int_doc_id+")";
		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;

		String	 str_query1 = "";
		if (int_doc_type == 4 || int_doc_type == 105 )
		{
//		str_query1 = " UPDATE "+p_str_tab2+" SET CORRES_MONTH_UNITS = ( select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL  WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = 1 ) "+
//															  " , PRV_MONTH_UNITS = ( select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL_PRVMON  WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = 1 ) "+
//			" where "+p_str_tab1+"_id = "+int_tab1_id;
			if (p_str_tab2.equalsIgnoreCase("MR_K_TAB2"))
			{

				if ((int_batch_no == 1 || int_batch_no == 2 || int_batch_no == 3 ) && billcyc_id_ref == 108)
				{


					str_query=" \n \n \n insert into "+p_str_tab2+" ("+p_str_tab1+"_id,"+
					"ISOVERLOOKED, \n"+
					"FEDER,"+
					"TARIF,"+
					"SANC_LOAD,"+
					"CUSTOMER_ID,"+
					"REF_NO,"+
					"MF,"+
					"METER_SEQ,"+
					"METER_RANGE,"+
					"PRE_METER_STATUS,"+
					"PRE_METER_READING,"+
					"CORRES_MONTH_UNITS,"+
					"ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,"+
					"METER_STATUS,"+
					"PRES_MR,"+
					"UNITS_ADVANCED,"+
					"UNITS_TOBE_BILLED,"+
					""+p_str_tab2+"_id,"+
					"CUST_STATUS,"+
					"REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD  ) ";
					str_query+=" select  "+int_tab1_id+","+
					" CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ,"+
					" LPAD(f_code,6,0),"+
					" LPAD(trf_code,2,0),"+
					" UMRD_LOAD,"+
					" UMRD_CUST_ID_REF,"+
					" (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)),"+
					" UMRMD_MULTIPLYINGFACTOR,"+
					" UMRMD_SETNO,"+
					" UMRMD_METERRANGE as meterRange,"+
					" UMRMD_PREVOUSMETERSTATUS as prev_meter_status,"+
					" UMRMD_PREVIOUSREADING, "+
					" UMRMD_CORRESPONDINGMONTHUNITS, "+
					" CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0,"+
					" CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END,"+
					" umrmd_presentreading,"+
					" umrmd_unitsadvanced,"+
					" UMRMD_UNITSTOBEBILLED,"+
					" umrmd_id,"+
					" UMRD_CUSTOMERSTATUS,"+
					  p_str_tab2.toUpperCase()+"_ID.NEXTVAL,CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD \n  ";
					str_query+=" from  tbl_doc_index ";
					str_query+=" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 \n ";
					str_query+=" inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref ";
					str_query+=" inner join tbl_mrdetail" + str_arc_txt + " on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF \n "
							  +" inner join tbl_mrmeterdetail" + str_arc_txt + " on umrd_id=umrmd_umrd_id_ref \n ";
					str_query+=" inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n ";
					str_query+=" Where DOC_ID = "+int_doc_id;
					str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n \n \n" ;

					System.out.println(1);
				}
				else
				{
					System.out.println(2);
					str_query="insert into "+p_str_tab2+" ("+p_str_tab1+"_id, \n "+
					"ISOVERLOOKED,"+
					"FEDER,"+
					"TARIF,"+
					"SANC_LOAD,"+
					"CUSTOMER_ID,\n "+
					"REF_NO,"+
					"MF,"+
					"METER_SEQ,"+
					"METER_RANGE,"+
					"PRE_METER_STATUS,"+
					"PRE_METER_READING,"+
					"CORRES_MONTH_UNITS,\n "+
					"ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,"+
					"METER_STATUS,"+
					"PRES_MR,"+
					"UNITS_ADVANCED,"+
					"UNITS_TOBE_BILLED,"+
					""+p_str_tab2+"_id,\n "+
					"CUST_STATUS,"+
					"REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD , ERR_DISC) ";
					str_query+=" select  "+int_tab1_id+","+
					" CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ,\n "+
					" LPAD(f_code,6,0),"+
					" LPAD(trf_code,2,0),"+
					" cust_load,"+
					" cust_id,"+
					" (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n "+
					" UMRMD_MULTIPLYINGFACTOR,"+
					" UMRMD_SETNO,"+
					" UMRMD_METERRANGE as meterRange,"+
					" UMRMD_PREVOUSMETERSTATUS as prev_meter_status,\n "+
					" UMRMD_PREVIOUSREADING, "+
					" UMRMD_CORRESPONDINGMONTHUNITS, \n  "+
					" CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' \n  ELSE 'Y' END,sysdate,0,sysdate,0,0,0,\n "+
					" CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END,"+
					" umrmd_presentreading, \n "+
					" umrmd_unitsadvanced,"+
					" UMRMD_UNITSTOBEBILLED,\n "+
					" umrmd_id,"+
					" UMRD_CUSTOMERSTATUS,\n "+
					  p_str_tab2.toUpperCase()+"_ID.NEXTVAL,CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD , UMRMD_UNITSADJUSTMENTREASON ";
					str_query+=" from  tbl_md_customers ";
				//	str_query+=" inner join  tbl_md_customermeterdetails  on  tbl_md_customers.cust_id=tbl_md_customermeterdetails.cmd_cust_id_ref ";
					str_query+=" inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no = "+ int_batch_no+" \n  ";
					str_query+=" inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_code  = " + int_subdiv +" \n ";
					str_query+=" inner join tbl_mrdetail" + str_arc_txt + " on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " +int_doc_id+" \n  inner join tbl_mrmeterdetail" + str_arc_txt + " on umrd_id=umrmd_umrd_id_ref \n   inner join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  \n  ";
					str_query+=" inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n  ";
					str_query+=" Where cust_connectiontype=1  \n ";
					str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9) \n  " ;
				}
			}
			else
			{
				System.out.println(3);
				str_query="insert into "+p_str_tab2+" ("+p_str_tab1+"_id, \n "+
				"ISOVERLOOKED,"+
				"FEDER,"+
				"TARIF,"+
				"SANC_LOAD, \n  "+
				"CUSTOMER_ID,"+
				"REF_NO,"+
				"MF,"+
				"METER_SEQ,"+
				"METER_RANGE, \n "+
				"PRE_METER_STATUS,"+
				"PRE_METER_READING,"+
				"CORRES_MONTH_UNITS, \n "+
				"ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, \n "+
				"METER_STATUS,"+
				"PRES_MR,"+
				"UNITS_ADVANCED, \n "+
				"UNITS_TOBE_BILLED,"+
				""+p_str_tab2+"_id, \n "+
				"CUST_STATUS,"+
				"REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS,LOCKTIMEREAD) \n ";
				str_query+=" select  "+int_tab1_id+","+
				" CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END ,\n "+
				" LPAD(f_code,6,0),"+
				" LPAD(trf_code,2,0),"+
				" UMRD_LOAD,"+
				" UMRD_CUST_ID_REF,"+
				" (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), \n "+
				" UMRMD_MULTIPLYINGFACTOR,"+
				" UMRMD_SETNO,"+
				" UMRMD_METERRANGE as meterRange, \n "+
				" UMRMD_PREVOUSMETERSTATUS as prev_meter_status,"+
				" UMRMD_PREVIOUSREADING, \n "+
				" UMRMD_CORRESPONDINGMONTHUNITS, "+
				" CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1  THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0,\n "+
				" CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n "+
				" umrmd_presentreading,"+
				" umrmd_unitsadvanced,"+
				" UMRMD_UNITSTOBEBILLED, \n "+
				" umrmd_id,"+
				" UMRD_CUSTOMERSTATUS,"+
				  p_str_tab2.toUpperCase()+"_ID.NEXTVAL,0 CUST_ISWAPDAEMPLOYEE,UMRMD_PREVIOUSMONTHUNITS,UMRMD_LOCKTIMEREAD  \n  ";
				str_query+=" from  tbl_doc_index ";
				str_query+=" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 \n  ";
				str_query+=" inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref ";
				str_query+=" inner join tbl_mrdetail" + str_arc_txt + " on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  \n "
						  +" inner join tbl_mrmeterdetail" + str_arc_txt + " on umrd_id=umrmd_umrd_id_ref \n  ";
				str_query+=" inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref \n  inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id  ";
				str_query+=" \n  Where DOC_ID = "+int_doc_id;
				str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n " ;

			}
		}
		else
		{
//		    str_query1 = " UPDATE "+p_str_tab4+" SET CORRES_MONTH_UNITS = ("+
//		    " select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL "+
//		 	" WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = CASE WHEN METER_CAT = '0' THEN '3' ELSE METER_CAT END "+
//			" ),PRV_MONTH_UNITS = ( select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL_PRVMON  WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = CASE WHEN METER_CAT = '0' THEN '3' ELSE METER_CAT END ) "+
//			" where "+p_str_tab1+"_id "+" = "+int_tab1_id;
			if (p_str_tab2.equalsIgnoreCase("MR_MDI_K_TAB4"))
			{
				str_query=" \n   \n  insert into "+p_str_tab4+" ("+p_str_tab1+"_id, \n "+
			  	"ISOVERLOOKED,"+
				"PREV_RESETNO,"+
				"METER_CAT,"+
				"RESETNO, \n "+
				"FEEDER,"+
				"TARIFF,"+
				"SANC_LOAD,"+
				"CUSTOMER_ID,"+
				"REF_NO,"+
				"MF,METER_SEQ,"+
				"METER_RANGE,"+
				"PRE_METER_STATUS, \n "+
				"PRE_METER_READING,"+
				"CORRES_MONTH_UNITS, \n "+
				"ISACTIVE,"+
				"CREATED,"+
			  	"CREATEDBY, \n "+
			  	"UPDATED,"+
			  	"UPDATEDBY,"+
			  	"AD_CLIENT_ID,"+
			  	"AD_ORG_ID,"+
			  	"METER_STATUS,"+
			  	"PRES_MR,"+
			  	"UNITS_ADVANCED,"+
			  	"UNITS_TOBE_BILLED,"+
			  	p_str_tab4+"_id,"+
			  	"CUST_STATUS,"+
			  	"REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS) \n ";
				str_query+=" \n  \n  select  "+int_tab1_id+","+
				" CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, \n "+
				" NVL(UMRMD_PREVIOUS_RESETNO,0),"+
	//			" case when cmd_metercategory=1 then 'KWH' else case when cmd_metercategory =2 then 'KVAH' else 'MDI' end end ,"+
				" case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n "+
				" UMRMD_RESETNO,"+
				" LPAD(f_code,6,0),"+
				" LPAD(trf_code,2,0),"+
				" cust_load,"+
				" cust_id,"+
				" (LPAD(b_no,2,0)  ||'-'|| ou_code ||'-'||LPAD(cust_consumerno,7,0)), \n "+
				" UMRMD_MULTIPLYINGFACTOR, \n "+
				" UMRMD_SETNO,"+
				" UMRMD_METERRANGE as meterRange,"+
				" UMRMD_PREVOUSMETERSTATUS as prev_meter_status,"+
				" UMRMD_PREVIOUSREADING, "+
				" UMRMD_CORRESPONDINGMONTHUNITS,"+
				" CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n "+
				" CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END,"+
				" umrmd_presentreading,"+
				" umrmd_unitsadvanced,"+
				" UMRMD_UNITSTOBEBILLED,"+
				" umrmd_id,"+
				" UMRD_CUSTOMERSTATUS,"+
				p_str_tab2.toUpperCase()+"_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS  \n  ";
				str_query+=" from  tbl_md_customers ";
			//	str_query+=" inner join  tbl_md_customermeterdetails  on  tbl_md_customers.cust_id=tbl_md_customermeterdetails.cmd_cust_id_ref ";
				str_query+=" ";
				str_query+=" inner join tbl_md_batches on  b_id = cust_b_id_ref and b_no = "+ int_batch_no+"  \n " ;
				str_query+=" inner join tbl_md_operationunits on ou_id = cust_ou_id_ref and ou_code = " + int_subdiv +" \n  " ;
				str_query+=" inner join tbl_mrdetail" + str_arc_txt + " on umrd_cust_id_ref = cust_id and umrd_doc_id_ref = " +int_doc_id+" \n  inner join tbl_mrmeterdetail" + str_arc_txt + " on umrd_id=umrmd_umrd_id_ref inner join tbl_doc_index on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION ";
				str_query+=" inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on UMRMD_F_ID_REF = f_id ";

				if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
				{
					str_query+=" Where cust_connectiontype = 2";
					str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)" ;
				}
				else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
				{
					str_query+=" Where cust_connectiontype='3'";
					str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,4,5,6,7,8,9)  \n  " ;
				}
			}
			else
			{
				str_query="insert into "+p_str_tab4+" ("+p_str_tab1+"_id,\n"+
			  	"ISOVERLOOKED, \n "+
				"PREV_RESETNO, \n "+
				"METER_CAT,"+
				"RESETNO,"+
				"FEEDER, \n "+
				"TARIFF,"+
				"SANC_LOAD,"+
				"CUSTOMER_ID, \n "+
				"REF_NO,"+
				"MF,METER_SEQ, \n "+
				"METER_RANGE,"+
				"PRE_METER_STATUS,"+
				"PRE_METER_READING, \n "+
				"CORRES_MONTH_UNITS,"+
				"ISACTIVE,"+
				"CREATED,"+
			  	"CREATEDBY, \n "+
			  	"UPDATED,"+
			  	"UPDATEDBY,"+
			  	"AD_CLIENT_ID, \n "+
			  	"AD_ORG_ID,"+
			  	"METER_STATUS,"+
			  	"PRES_MR,"+
			  	"UNITS_ADVANCED, \n "+
			  	"UNITS_TOBE_BILLED,"+
			  	p_str_tab4+"_id,"+
			  	"CUST_STATUS,"+
			  	"REC_ID,CUST_ISWAPDAEMPLOYEE,PRV_MONTH_UNITS) \n ";
				str_query+=" select  "+int_tab1_id+","+
				" CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END,"+
				" NVL(UMRMD_PREVIOUS_RESETNO,0),"+
	//			" case when cmd_metercategory=1 then 'KWH' else case when cmd_metercategory =2 then 'KVAH' else 'MDI' end end ,"+
				" case when umrmd_metercategory = 3 then 0 else umrmd_metercategory end, \n "+
				" UMRMD_RESETNO,"+
				" LPAD(f_code,6,0),"+
				" LPAD(trf_code,2,0),"+
				" UMRD_LOAD,"+
				" UMRD_CUST_ID_REF,"+
				" (LPAD(DOCE_B_ID_REF,2,0)  ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), \n "+
				" UMRMD_MULTIPLYINGFACTOR,"+
				" UMRMD_SETNO,"+
				" UMRMD_METERRANGE as meterRange, \n "+
				" UMRMD_PREVOUSMETERSTATUS as prev_meter_status,"+
				" UMRMD_PREVIOUSREADING, "+
				" UMRMD_CORRESPONDINGMONTHUNITS,"+
				" CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END,sysdate,0,sysdate,0,0,0, \n "+
				" CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, \n "+
				" umrmd_presentreading,  \n "+
				" umrmd_unitsadvanced,"+
				" UMRMD_UNITSTOBEBILLED,"+
				" umrmd_id,"+
				" UMRD_CUSTOMERSTATUS,"+
				p_str_tab2.toUpperCase()+"_ID.NEXTVAL,UMRMD_VOLTSPHASEWIRES,UMRMD_PREVIOUSMONTHUNITS   \n ";
				str_query+=" from  tbl_doc_index  \n ";
				str_query+=" INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0  \n ";
				str_query+=" inner join tbl_md_operationunits on ou_id = DOCE_ou_id_ref  \n ";
				str_query+=" inner join tbl_mrdetail" + str_arc_txt + " on doc_id = umrd_doc_id_ref and UMRD_VERSION = DOC_CURRENTVERSION  \n "
						  +" inner join tbl_mrmeterdetail" + str_arc_txt + " on umrd_id=umrmd_umrd_id_ref  \n  ";
				str_query+=" inner join tbl_md_tariffs on trf_id = umrd_trf_id_ref inner join tbl_md_feeders  on  UMRMD_F_ID_REF = f_id \n  ";
				str_query+=" Where DOC_ID = "+int_doc_id;
				str_query+=" and NVL(UMRMD_METERSTATUS,0) in (0,1,2,3,4,5,6,7,8,9)  \n  " ;
			}


		}
         System.out.println("query of insertion is ...  \n \n \n  \n \n  \n \n  \n \n "+str_query+" \n \n  \n \n  \n \n  \n \n");
		p_doc_userData.prt_vid_setQuery(str_query);
		if(!p_doc_userData.pbl_bln_executeQuery())
			return false;

//		if (! prv_bln_addTransaction(p_doc_userData, str_query1))
//		{
//			System.out.println("******** Error in qury = "+ str_query1);
//			return false;
//		}



		pbl_cls_CMDocument doc_userData1 = new pbl_cls_CMDocument();


		String tab_val = p_str_tab2;
//		str_query= "select umrmd_id,TO_STRING(CAST(COLLECT(UMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors,TO_VSTRING(CAST(COLLECT(UMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC "+
//		" from tbl_mrerrors" + str_arc_txt + " inner join tbl_mrmeterdetail" + str_arc_txt + " on  UMRE_UMRMD_ID_REF = umrmd_id inner join tbl_mrdetail" + str_arc_txt + " on UMRMD_UMRD_ID_REF =umrd_id where  umrd_doc_id_ref = " +int_doc_id+" group by umrmd_id ";

		str_query= "select umrmd_id,TO_STRING(CAST(COLLECT(UMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors,TO_VSTRING(CAST(COLLECT(UMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC "+
		" from tbl_mrdetail" + str_arc_txt + "  inner join tbl_doc_index on doc_id = umrd_doc_id_ref AND umrd_version = doc_currentversion  inner join tbl_mrmeterdetail" + str_arc_txt + " on  UMRMD_UMRD_ID_REF =umrd_id   inner join tbl_mrerrors" + str_arc_txt + " on UMRE_UMRMD_ID_REF = umrmd_id where  doc_id = " +int_doc_id+" group by umrmd_id ";

		doc_userData1.pbl_bln_addNewTable("TErrors",str_query);
		while (doc_userData1.pbl_bln_isNextRowAvailable("TErrors"))
		{
			if (str_doc_type.trim().equalsIgnoreCase("General"));
			else
			{
				tab_val = p_str_tab4;
			}
			str_query="update "+tab_val+" set EXCEPTIONS = '"+doc_userData1.pbl_str_getData("TErrors","Errors")+"', ERR_DISC = '"+doc_userData1.pbl_str_getData("TErrors","ERR_DESC")+"'  where "+tab_val+"_ID ="+doc_userData1.pbl_str_getData_str("TErrors","umrmd_id")+" and "+p_str_tab1+"_id = "+int_tab1_id;
			p_doc_userData.prt_vid_setQuery(str_query);
			if(!p_doc_userData.pbl_bln_executeQuery())
				return false;

		}
			if (p_str_tab1.equalsIgnoreCase("MR_VD_TAB1"))
			if (int_doc_status != 3 )
			{
				str_query = "update mr_vd_tab3 set isselected='N'";
				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return false;


			}
			else
			{
				str_query = "update mr_vd_tab3 set isselected='Y'";
				p_doc_userData.prt_vid_setQuery(str_query);
				if(!p_doc_userData.pbl_bln_executeQuery())
					return false;
			}



	}catch(Exception e){System.out.println("Error in DB connection in ********** prv_bln_ViewDetail_KeyPunch()\n"); e.printStackTrace();return false;}

	return true;

}//prv_bln_ViewDetail_KeyPunch()

public boolean pbl_bln_viewDetail(pbl_cls_CMDocument p_doc_userData)
{	
	return prv_bln_ViewDetail_KeyPunch_arc(p_doc_userData,"MR_VD_TAB1","MR_VD_TAB2","MR_MDI_VD_TAB4", "MR_VD_TAB3");
	
}//end of pbl_bln_viewDetail...()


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



/*
public void pbl_vid_showWindow(String p_str_name)
{
		AWindow MRPE=new AWindow();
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


			}
			else
			{
				System.out.println("Invalid Window ID (CMStateManager)");
				return ;
			}

		}catch(Exception e){System.out.println("Error in DB connection in ************ showWindow(String name)");}

		boolean bln_ok=MRPE.initWindow(int_windowid,null);
		if(!bln_ok) System.out.println("Error in window showing in CMStatemanager.showWindow()");
		MRPE.pack();
		AEnv.showCenterScreen(MRPE);


}//end of showWindow

*/
/*
this class is covered by filter developed by fazal.
public void pbl_vid_generateDataForMRControlPanel(pbl_cls_CMDocument p_doc_userData)
{
	String str_query;
	str_query="delete from MR_CP_Tab2";
	p_doc_userData.prt_vid_setQuery(str_query);
	if (p_doc_userData.pbl_bln_executeQuery())
		System.out.println("Successfull\t"+	str_query);
	else
		System.out.println("Unsuccessfull\t"+	str_query);
	System.out.println("Total table in p_doc_userData = "+ p_doc_userData.pbl_int_getTotalTables());

	int batchno=0,int_subdiv=0;
	String str_doc_type="";

	if (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab1"))
	{
		if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab1", "BATCHNO"))
			batchno=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab1","BATCHNO"));
		else batchno = -1;

		if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab1", "SUBDIV"))
			int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab1","SUBDIV"));
		else int_subdiv = -1;

		if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab1", "TYPE"))
			str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab1","TYPE");
		else str_doc_type = "";
	}
	else
	{
		System.out.println("Data selected in Filter is invalid");
		return;
	}


	if (batchno == -1 && int_subdiv == -1)
	{
		System.out.println("Please enter int_subdiv or batchno atleast!");
		return;
	}

	str_query=" select doce_b_id_ref as batchno,doce_ou_id_ref as int_subdiv,	doct_name as str_doc_type,docs_name as status, ubsd_mrfinaldate as schaduled_date, doch_timestamp as actual_date  from  tbl_doc_entities  inner join  tbl_doc_index  on  tbl_doc_entities.doce_doc_id_ref=tbl_doc_index.doc_id  inner join  tbl_doc_status  on  tbl_doc_index.doc_docs_id_ref=tbl_doc_status.docs_id   inner join  tbl_doc_types  on  tbl_doc_index.doc_doct_id_ref=tbl_doc_types.doct_id  inner join  tbl_billingscheduledetail  on  tbl_doc_index.doc_id=tbl_billingscheduledetail.ubsd_doc_id_ref  inner join  tbl_md_billingcycles  on  tbl_doc_index.doc_billcyc_id_ref=tbl_md_billingcycles.billcyc_id  inner join  tbl_doc_history  on  tbl_doc_index.doc_id = tbl_doc_history.doch_doc_id_ref ";
	if (batchno != -1)
		str_query+="where  doce_b_id_ref = "+batchno+ " ";
	else
		str_query+="where  ";
	if (int_subdiv != -1)
		str_query+="and doce_ou_id_ref like ('"+int_subdiv+ "%') ";
	 if(str_doc_type != "")
		str_query+="and doct_name like ('"+str_doc_type+ "%') ";
	str_query+="and DOCE_CUST_ID_REF = 0 and DOCE_CONSUMERNO = 0 and billcyc_iscurrent='01' order by batchno, int_subdiv ";

	if (p_doc_userData.pbl_bln_canIAddMoreTable())
	{
		if (p_doc_userData.pbl_bln_addNewTable("datafortab2",str_query))
			System.out.println("table added successfully:____datafortab2_____");
		else
			System.out.println("table did not added successfully:____datafortab2_____");
	}
	else
		System.out.println("sorry you cannot add more tables\n");


	System.out.println(str_query);

	int id=1000000;

	while (p_doc_userData.pbl_bln_isNextRowAvailable("datafortab2"))
	{
			id++;
			String status = p_doc_userData.pbl_str_getData("datafortab2","status");
			if(status.equalsIgnoreCase("finalized"))
				str_query="insert into mr_cp_tab2(BATCHNO,SUBDIV,TYPE,STATUS,SCHEDULED_DATE,ACTUAL_DATE,ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,ISSELECTED,mr_cp_tab2_id) values("+Integer.parseInt(p_doc_userData.pbl_str_getData("datafortab2","Batchno"))+","+Integer.parseInt(p_doc_userData.pbl_str_getData("datafortab2","Subdiv"))+",'"+(String)p_doc_userData.pbl_str_getData("datafortab2","TYPE")+"','"+p_doc_userData.pbl_str_getData("datafortab2","status")+"',"+"to_date('"+ p_doc_userData.pbl_str_getData("datafortab2","schaduled_date")+"','yyyy-mm-dd'),to_date('"+p_doc_userData.pbl_str_getData("datafortab2","ACTUAL_DATE")+"','yyyy-mm-dd'),'Y',sysdate,0,sysdate,0,0,0,'N',"+id+")";
			else
				str_query="insert into mr_cp_tab2(BATCHNO,SUBDIV,TYPE,STATUS,SCHEDULED_DATE,ACTUAL_DATE,ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,ISSELECTED,mr_cp_tab2_id) values("+Integer.parseInt(p_doc_userData.pbl_str_getData("datafortab2","Batchno"))+","+Integer.parseInt(p_doc_userData.pbl_str_getData("datafortab2","Subdiv"))+",'"+(String)p_doc_userData.pbl_str_getData("datafortab2","TYPE")+"','"+p_doc_userData.pbl_str_getData("datafortab2","status")+"',"+"to_date('"+ p_doc_userData.pbl_str_getData("datafortab2","schaduled_date")+"','yyyy-mm-dd'),'','Y',sysdate,0,sysdate,0,0,0,'N',"+id+")";
			p_doc_userData.prt_vid_setQuery(str_query);
			if (p_doc_userData.pbl_bln_executeQuery())
				System.out.println("\nsuccessfully executed:\n"+str_query);
			str_query="commit";
			p_doc_userData.prt_vid_setQuery(str_query);
			if (p_doc_userData.pbl_bln_executeQuery())
				System.out.println("\nsuccessfully executed:\n"+str_query);
	}//end of while()

}//end of loadMRControlPanelData()
*/
private boolean prv_bln_addTransaction (pbl_cls_Document bpdoc_doc, String str_query)
{
	if (bpdoc_doc.pbl_bln_AddToTransaction(str_query))
	{
		System.out.println("Successfull\t"+	str_query);
		return true;
	}
	else
	{
		System.out.println("Unsuccessfull\t"+	str_query);
		if(bpdoc_doc.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}
	}

}

public boolean pbl_bln_generateMRPreEnter(pbl_cls_CMDocument p_doc_userData, int p_int_recordID)
{
//123456
	System.out.println("pbl_vid_generateMRPreEnter() start");

	int int_doc_id=-1;
	int int_batch_no=-1,int_subdiv=-1, int_parentLink=-1;
	String str_doc_type="",str_query="",billing_cycle;
	Hashtable hshtbl_umrdID = new Hashtable();
	int int_mr_pe_tab1_id = 0;
	int int_mr_pe_tab3_id = 0;
	p_doc_userData.prt_vid_setQuery("SELECT MR_PE_ID.NEXTVAL FROM DUAL");
	try
	{
		int_mr_pe_tab1_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
		m_int_parentLink = int_parentLink =int_mr_pe_tab1_id;
	}
	catch(Exception e)
	{
		System.out.println("**** Error in getting MR_PE_ID sequence nexval ");
		return false;
	}

	p_doc_userData.prt_vid_setQuery("SELECT MR_PE_TAB3_ID.NEXTVAL FROM DUAL");
	try
	{
		int_mr_pe_tab3_id = Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		System.out.println("**** Error in getting MR_PE_TAB3_ID sequence nexval ");
		return false;
	}

	System.out.println("***** int_mr_pe_tab1_id = "+ int_mr_pe_tab1_id);
	System.out.println("***** int_mr_pe_tab3_id = "+ int_mr_pe_tab3_id);

	while (p_doc_userData.pbl_bln_isNextRowAvailable("mr_cp_tab2"))
	{
		if(p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "ISSELECTED"))
			if (p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='y' ||p_doc_userData.pbl_str_getData("mr_cp_tab2", "ISSELECTED").charAt(0)=='Y' )
			{
				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "BATCHNO"))
					int_batch_no=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","BATCHNO"));
				else int_batch_no = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "SUBDIV"))
					int_subdiv=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","SUBDIV"));
				else int_subdiv = -1;

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "TYPE"))
					str_doc_type=(String)p_doc_userData.pbl_str_getData("mr_cp_tab2","TYPE");
				else str_doc_type = "";

				if (p_doc_userData.pbl_bln_isColAvailable("mr_cp_tab2", "doc_id"))
					int_doc_id=Integer.parseInt((String)p_doc_userData.pbl_str_getData("mr_cp_tab2","doc_id"));
				else int_doc_id = -1;

				break;
			}

	}

	if (int_batch_no==-1 && int_subdiv==-1)
	{
		System.out.println("pbl_bln_generateMRPreEnter()----> No row is selected in mr_cp_tab2");
		return false;
	}
	try
	{


		str_query="select doc_docs_id_ref from  tbl_doc_index where doc_id = "+ int_doc_id;
		p_doc_userData.prt_vid_setQuery(str_query);
		try
		{
			int int_doc_status= Integer.parseInt(p_doc_userData.pbl_bln_executeQuery(1));
			if (! (int_doc_status==1))
			{
				System.out.println("Document already created/genereated------>pbl_vid_generateMRPreEnter()");
				return false;
			}
		}

		catch(Exception e)
		{
			System.out.println("pbl_vid_generateMRPreEnter()---->Document id of current month for bbo="+int_batch_no+" and int_subdiv="+int_subdiv+" and str_doc_type ="+str_doc_type+" not exist");return false;
		}

		System.out.println(str_query);

		str_query="select billcyc_month as month from tbl_md_billingcycles where billcyc_id=(select doc_billcyc_id_ref from tbl_doc_index where doc_id="+int_doc_id+") ";
		p_doc_userData.prt_vid_setQuery(str_query);

		billing_cycle = p_doc_userData.pbl_bln_executeQuery(1);
		if(billing_cycle=="")
			{
				System.out.println("pbl_vid_generateMRPreEnter()---->current month date not exist");return false;
			}

		System.out.println("pbl_vid_generateMRPreEnter() documentid="+int_doc_id);

		if (! p_doc_userData.pbl_bln_StartTransaction())
		{
			System.out.println("Transaction not started.------>pbl_vid_generateMRPreEnter()");
			return false;
		}


		str_query="delete from mr_pe_tab1 where MR_PE_ID = "+ int_parentLink;
		//str_query="delete from mr_pe_tab1 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}
		str_query="delete from mr_pe_tab3 where MR_PE_ID = "+ int_parentLink;
		//str_query="delete from mr_pe_tab3 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}




		str_query="delete from mr_pe_tab2 where MR_PE_ID = "+ int_parentLink;
		//str_query="delete from mr_pe_tab2 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		str_query="delete from mr_mdi_pe_tab4 where MR_PE_ID = "+ int_parentLink;
		//str_query="delete from mr_mdi_pe_tab4 ";

		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		str_query="insert into mr_pe_tab1( MR_PE_ID, BILLING_CYCLE, BATCHNO, SUBDIV , TYPE, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID, DOC_ID,ACR_DOC_ID_REF ) ";
		str_query+="values("+int_mr_pe_tab1_id+" ,to_char(to_date('"+billing_cycle+"','yyyy-mm-dd'),'Month yyyy'), "+int_batch_no+", "+int_subdiv+",'"+ str_doc_type +"','Y',sysdate,0,sysdate,0,0,0,"+int_doc_id+","+int_doc_id+")";


		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		String str_query1 = "";
		if (str_doc_type.equalsIgnoreCase("General") || str_doc_type.equalsIgnoreCase("MRDetailMigration"))
		{
//			str_query1 = " UPDATE mr_pe_tab2 SET CORRES_MONTH_UNITS = ("+
//			" select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL "+
//			" WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = 1 "+
//			" AND doc_id = "+int_doc_id+") "+
//			"where MR_PE_ID = "+int_mr_pe_tab1_id;

			str_query="insert into mr_pe_tab2 (MR_PE_ID,"+
			"FEDER,"+
			"TARIF,"+
			"SANC_LOAD,"+
			"CUSTOMER_ID,"+
			"REF_NO,"+
			"MF,"+
			"METER_SEQ,"+
			"METER_RANGE,"+
			"PRE_METER_STATUS,"+
			"PRE_METER_READING,"+
			"CORRES_MONTH_UNITS,"+
			"ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,mr_pe_tab2_id) ";
			str_query+=" select  "+int_mr_pe_tab1_id+","+
			" f_code,"+
			" trf_code,"+
			" cust_load,"+
  			" cust_id,"+
			" (lpad(b_no,2,0)||'-'|| ou_code ||'-'||lpad(cust_consumerno,8,0)),"+
			" cmd_multiplyingfactor,"+
			" cmd_setno,"+
			" cmd_meterrange as meterRange,"+
			" case when cmd_meterstatus = 0 then '' else ''||cmd_meterstatus end as prev_meter_status,"+
			" cmd_Presentreading, "+
			" (SELECT umrmd_unitstobebilled FROM UNITSBILLEDVIEWGENRAL  WHERE UNITSBILLEDVIEWGENRAL.umrd_cust_id_ref = tbl_md_customers.CUST_ID  AND UNITSBILLEDVIEWGENRAL.umrmd_setno = tbl_md_customermeterdetails.cmd_setno AND UNITSBILLEDVIEWGENRAL.UMRMD_METERCATEGORY = 1 ), "+
			" 'Y',sysdate,0,sysdate,0,0,0,mr_pe_tab2_id.nextval  "+
			" FROM tbl_doc_index  "+
			" inner join tbl_doc_entities on doce_doc_id_ref = doc_id AND doce_cust_id_ref = 0  AND doc_id =  "+int_doc_id+" "+
			" inner join tbl_md_customers on cust_b_id_ref = doce_b_id_ref AND cust_ou_id_ref = doce_OU_id_ref "+
			" inner join tbl_md_customermeterdetails on cust_id = cmd_cust_id_ref "+
			" AND cmd_meterstatus >= case when abs(cust_status) = 2 then -2 else 0 END "+
			" AND CMD_METER_ID = case when cust_status <> 2 then CMD_METER_ID else  "+
			" (SELECT MAX(I.CMD_METER_ID) FROM TBL_MD_CUSTOMERMETERDETAILS I WHERE I.CMD_SETNO = 1 "+
			" AND I.CMD_METERCATEGORY = 1 "+
			" AND I.CMD_CUST_ID_REF = cust_id ) END "+
			" inner join tbl_md_operationunits on  ou_id = cust_ou_id_ref "+
			" inner join tbl_md_batches on  b_id = cust_b_id_ref "+
			" inner join  tbl_md_feeders  on  tbl_md_customermeterdetails.cmd_f_id_ref= tbl_md_feeders.f_id "+
			" inner join tbl_md_tariffs on trf_id = cust_trf_id_ref "+
			" inner join TBL_MD_METERTYPES on MT_ID = CMD_MT_ID_REF ";

//			str_query+=" from  tbl_md_customers inner join  tbl_md_customermeterdetails  on  tbl_md_customers.cust_id=tbl_md_customermeterdetails.cmd_cust_id_ref inner join  tbl_md_feeders  on  tbl_md_customermeterdetails.cmd_f_id_ref= tbl_md_feeders.f_id ";
//			str_query+=" inner join tbl_md_tariffs on trf_id = cust_trf_id_ref inner join tbl_md_batches on  b_id = cust_b_id_ref ";
//			str_query+=" inner join tbl_md_operationunits on ou_id = cust_ou_id_ref ";
//			str_query+=" where   cust_b_id_ref= (select b_id from tbl_md_batches where b_no = "+ int_batch_no+") ";
//			str_query+=" and cust_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = " + int_subdiv +")";
//			str_query+=" and cust_connectiontype='1'";
//			str_query+=" and CMD_METERSTATUS in (0,1,2,3,4,5,6,7,8) " ;

		}

		else
		{
//			str_query1 = " UPDATE mr_mdi_pe_tab4 SET CORRES_MONTH_UNITS = ("+
//			" select umrmd_unitstobebilled from UNITSBILLEDVIEWGENRAL "+
//			" WHERE CUSTOMER_ID =umrd_cust_id_ref AND umrmd_setno = METER_SEQ AND UMRMD_METERCATEGORY = case when METER_CAT='KWH' then 1 else case when METER_CAT ='KVAH' then 2 else 3 end end "+
//			" AND doc_id = "+int_doc_id+")"+
//			" where MR_PE_ID = "+int_mr_pe_tab1_id;


			str_query="insert into mr_mdi_pe_tab4 (MR_PE_ID,"+
			"RESETNO,"+
			"FEEDER,"+
			"TARIFF,"+
			"SANC_LOAD,"+
			"CUSTOMER_ID,"+
			"REF_NO,"+
			"MF,"+
			"METER_SEQ,"+
			"METER_RANGE,"+
			"PRE_METER_STATUS,"+
			"PRE_METER_READING,"+
			"CORRES_MONTH_UNITS,"+
			"ISACTIVE,"+
			"CREATED,"+
			"CREATEDBY,"+
			"UPDATED,"+
			"UPDATEDBY,"+
			"AD_CLIENT_ID,"+
			"AD_ORG_ID,"+
			"METER_CAT) ";
			str_query+=" select  "+int_mr_pe_tab1_id+","+
			" cmd_resetno,"+
			" f_code,"+
			" trf_code,"+
			" cust_load,"+
			" cust_id,"+
			" (lpad(b_no,2,0)||'-'||ou_code||'-'||lpad(cust_consumerno,8,0)),"+
			" cmd_multiplyingfactor,"+
			" cmd_setno,"+
			" cmd_meterrange as meterRange,"+
			" case when cmd_meterstatus = 0 then '' else ''||cmd_meterstatus end as prev_meter_status,"+
			" cmd_Presentreading, "+
			" (SELECT umrmd_unitstobebilled FROM UNITSBILLEDVIEWGENRAL  WHERE UNITSBILLEDVIEWGENRAL.umrd_cust_id_ref = tbl_md_customers.CUST_ID  AND UNITSBILLEDVIEWGENRAL.umrmd_setno = tbl_md_customermeterdetails.cmd_setno AND UNITSBILLEDVIEWGENRAL.UMRMD_METERCATEGORY = 1 ), "+
			" 'Y',sysdate,0,sysdate,0,0,0, case when cmd_metercategory=1 then 'KWH' else case when cmd_metercategory =2 then 'KVAH' else 'MDI' end end ";
			str_query+=" from  tbl_md_customers inner join  tbl_md_customermeterdetails  on  tbl_md_customers.cust_id=tbl_md_customermeterdetails.cmd_cust_id_ref inner join  tbl_md_feeders  on  tbl_md_customermeterdetails.cmd_f_id_ref= tbl_md_feeders.f_id ";
			str_query+=" inner join tbl_md_tariffs on trf_id = cust_trf_id_ref inner join tbl_md_batches on  b_id = cust_b_id_ref ";
			str_query+=" inner join tbl_md_operationunits on ou_id = cust_ou_id_ref ";
			str_query+=" where   cust_b_id_ref= (select b_id from tbl_md_batches where b_no = "+ int_batch_no+") ";
			str_query+=" and cust_ou_id_ref = (select ou_id from tbl_md_operationunits where ou_code = " + int_subdiv +") ";
			if (str_doc_type.equalsIgnoreCase("Ind. (upto 500KW)"))
			{
				str_query+=" and cust_connectiontype = 2";
				str_query+=" and CMD_METERSTATUS in (0,4,5,6,8)" ;
			}
			else if (str_doc_type.equalsIgnoreCase("Ind. (over 500KW)"))
			{
				str_query+=" and cust_connectiontype='3'";
				str_query+=" and CMD_METERSTATUS in (0,4,5,6,8) " ;
			}

		}


		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

//		if (! prv_bln_addTransaction(p_doc_userData, str_query1))
//		{
//			System.out.println("******** Error in qury = "+ str_query1);
//			return false;
//		}

		str_query = "insert into mr_pe_tab3 (PRINT_PRE_ENTER,GENERATE_SOFT_COPY,PROCEED,ISACTIVE,CREATED,CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID,MR_PE_TAB3_ID,MR_PE_ID) "+
					"values('Y','N','','Y',sysdate,0,sysdate,0,0,0,"+ int_mr_pe_tab3_id +", "+int_mr_pe_tab1_id+")";
		if (! prv_bln_addTransaction(p_doc_userData, str_query))
		{
			System.out.println("******** Error in qury = "+ str_query);
			return false;
		}

		if(p_doc_userData.pbl_bln_CommitTransaction())
		{
			System.out.println("CommitTransaction");
			return true;
		}
		else if(p_doc_userData.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}

	}catch(Exception e)
	{
		System.out.println("Error in DB connection in ********** loadMRpreenterData()\n"); e.printStackTrace();
		if(p_doc_userData.pbl_bln_RollbackTransaction())
		{
			System.out.println("RollbackTransaction");
			return false;
		}
		else
		{
			System.out.println("RollbackTransaction failure");
			return false;
		}
	}


}//end of loadDataInMRPreEnter()

public boolean pbl_bln_generateDataForMRKeypunch(pbl_cls_CMDocument p_doc_userData)
{


return prv_bln_ViewDetail_KeyPunch(p_doc_userData,"MR_K_TAB1","MR_K_TAB2","MR_MDI_K_TAB4","MR_K_TAB3");

}//end of generateDataForMRKeypunch()




protected void prepare()
{
}

}//end of CMStatemanager class

class cls_MeterReplacementData
{
	private int m_int_UnitsToBeBilled = -1;
	private int m_int_ResetNo = -1;
	private float m_flt_NewMeterInitialMR = -1;

	private float m_flt_UnitsAdvanced = -1;


	private float m_flt_NewMeterMF;
	private int m_int_BillingDocID;
	private int m_int_SetNo;
	private int m_int_Category;
	private int m_int_CustID;
	private int m_Doc_ID;

	String str_query;
	pbl_cls_Document m_userDoc = new pbl_cls_Document();


	public cls_MeterReplacementData(int p_int_custID)//int p_int_conNo, int p_int_setNo)
	{
		//prv_vid_setData();
	}

	public cls_MeterReplacementData(int p_int_custID, int p_int_setNo, int p_int_category, int p_int_BillingDocID)
	{
		m_int_CustID =  p_int_custID;
		m_int_SetNo = p_int_setNo;
		m_int_Category = p_int_category;
		m_int_BillingDocID = p_int_BillingDocID;
		//prv_vid_setData();

//		m_int_UnitsToBeBilled   = pbl_int_getUnitsToBeBilled();
//		m_flt_NewMeterInitialMR = pbl_flt_getNewMeterInitialMR();
//		m_flt_UnitsAdvanced     = prv_flt_getUnitsAdvanced();
//		m_flt_NewMeterMF        = prv_flt_getNewMeterMF();
//		m_int_ResetNo 			= prv_int_getNewMeterResetNo();

	}
	public boolean pbl_bln_isMCODataExist()
	{
		m_int_UnitsToBeBilled   = pbl_int_getUnitsToBeBilled();
		m_flt_NewMeterInitialMR = pbl_flt_getNewMeterInitialMR();
		m_flt_UnitsAdvanced     = prv_flt_getUnitsAdvanced();
		m_flt_NewMeterMF        = prv_flt_getNewMeterMF();
		m_int_ResetNo 			= prv_int_getNewMeterResetNo();

		if (m_int_UnitsToBeBilled == -1 || m_flt_NewMeterInitialMR == -1 )
			return false;
		else
			return true;
	}


	public int pbl_int_getU2BB()
	{
		//m_int_UnitsToBeBilled   = pbl_int_getUnitsToBeBilled();
		return m_int_UnitsToBeBilled;
	}
	public int pbl_int_getResetNo()
	{
		//m_int_ResetNo 			= prv_int_getNewMeterResetNo();
		return m_int_ResetNo;
	}
//	public float pbl_flt_getUnitsAdvanced()
//	{
//		m_flt_UnitsAdvanced     = prv_flt_getUnitsAdvanced();
//		return m_flt_UnitsAdvanced;
//	}

	public float pbl_flt_getInitialMR()
	{
		//m_flt_NewMeterInitialMR = pbl_flt_getNewMeterInitialMR();
		return m_flt_NewMeterInitialMR;
	}

	public float pbl_flt_getInitialfMF()
	{
		//m_flt_NewMeterMF        = prv_flt_getNewMeterMF();
		return m_flt_NewMeterMF ;
	}

	public String pbl_PreviousMonthMRDate;
	public String pbl_CurrentMonthMRDate;
	public int pbl_DocID;

	private void prv_vid_setData()
	{
	}

	private void prv_vid_setData2()
	{

		System.out.println("MCO m_int_BillingDocID = "+ m_int_BillingDocID);
		System.out.println("MCO pbl_PreviousMonthMRDate = "+ pbl_PreviousMonthMRDate);
		System.out.println("MCO pbl_CurrentMonthMRDate = "+ pbl_CurrentMonthMRDate);

		Hashtable hst_DLB =  new Hashtable();

		if (CmEnv.getBillHistoryClassValue(m_int_BillingDocID) == null)
		{
//		if (m_int_BillingDocID != pbl_DocID)
//		{
//			pbl_DocID = m_int_BillingDocID;
//			Hashtable hst_DLB =  new Hashtable()

			hst_DLB.put("DOC_ID",m_int_BillingDocID);


			str_query = "(SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
		 								    +" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
										    +" AND UBSD_B_ID_REF = (Select doce_B_ID_REF from tbl_doc_entities where  doce_doc_id_ref = "+m_int_BillingDocID+" and doce_cust_id_ref = 0) ) ";

			m_userDoc.prt_vid_setQuery(str_query);
			try
			{
				pbl_PreviousMonthMRDate = m_userDoc.pbl_bln_executeQuery(1);
				hst_DLB.put("pbl_PreviousMonthMRDate",pbl_PreviousMonthMRDate);

			}
			catch(Exception e)
			{
	//			e.printStackTrace();

			}

				str_query = "(SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
												+" FROM TBL_BILLINGSCHEDULEDETAIL  "
												+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
												+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
												+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
												+" AND UBSD_B_ID_REF = (Select doce_B_ID_REF from tbl_doc_entities where  doce_doc_id_ref = "+m_int_BillingDocID+" and doce_cust_id_ref = 0) ) ";
			m_userDoc.prt_vid_setQuery(str_query);
			try
			{
				pbl_CurrentMonthMRDate = m_userDoc.pbl_bln_executeQuery(1);
				hst_DLB.put("pbl_CurrentMonthMRDate",pbl_CurrentMonthMRDate);
			}
			catch(Exception e)
			{
	//			e.printStackTrace();

			}

			CmEnv.setBillHistoryClassValue (m_int_BillingDocID,hst_DLB);

		}

		hst_DLB = CmEnv.getBillHistoryClassValue(m_int_BillingDocID);

		pbl_PreviousMonthMRDate = hst_DLB.get("pbl_PreviousMonthMRDate").toString();
		pbl_CurrentMonthMRDate = hst_DLB.get("pbl_CurrentMonthMRDate").toString();
		pbl_DocID = Integer.parseInt(hst_DLB.get("DOC_ID").toString());

	}
	public boolean pbl_bln_isMCOExist()
	{


//		System.out.println("***//*//*/*/*/*/*    "+m_int_CustID);
//		if(true)
//			return false;
		//if(pbl_PreviousMonthMRDate == null || pbl_CurrentMonthMRDate == null  || pbl_PreviousMonthMRDate.equals("") || pbl_CurrentMonthMRDate.equals(""))
			//return false;

		/*str_query = "  SELECT COUNT(*) "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					//+" INNER JOIN TBL_METERDETAILS ON DOC_ID = UCMD_DOC_ID_REF AND UCMD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					//+" inner join tbl_md_customers on cust_id = umrd_cust_id_ref "
					+" WHERE DOC_DOCT_ID_REF = 36 "
					+" AND DOC_DOCS_ID_REF = 10 AND DOC_ISPOSTED = 0 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND umrd_cust_id_ref = "+m_int_CustID+" "
					//+" AND UCMD_SETNO = "+ m_int_SetNo
					//+" AND UCMD_METERCATEGORY = "+ m_int_Category

					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
					//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') >  "+pbl_PreviousMonthMRDate
					//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+pbl_CurrentMonthMRDate ;
		 */
		str_query = "  SELECT MAX(DOC_ID) "
			+" FROM TBL_METERDETAILS_MU_DATAENTRY "
			+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UCMD_DOC_ID_REF AND UCMD_VERSION = DOC_CURRENTVERSION "
			+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
			+" WHERE DOC_DOCT_ID_REF = 36 "
			+" AND DOC_DOCS_ID_REF = 10 AND DOC_ISPOSTED = 0 "
			+" AND DOC_BILLCYC_ID_REF >= (SELECT BILLCYC_ID-1 FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
			+" AND UCMD_cust_id_ref = "+m_int_CustID+" "
			+" AND UCMD_SETNO = "+ m_int_SetNo
			+" AND UCMD_METERCATEGORY = "+ m_int_Category;
//		System.out.println("Checking MCO query By Najib ...2..    "+str_query) ;
		
		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_Doc_ID = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
			if(m_Doc_ID > 0)
				return true;
			else
				return false;
		}
		catch(Exception e)
		{
//			e.printStackTrace();

		}

		return false;
	}


	private float prv_flt_getNewMeterMF()
	{
		str_query = "  SELECT UCMD_MULTIPLYINGFACTOR "
					+" FROM TBL_MRMETERDETAIL_MU_DATAENTRY "
					+" INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_METERDETAILS_MU_DATAENTRY ON DOC_ID = UCMD_DOC_ID_REF AND UCMD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 36 "
					+" AND DOC_DOCS_ID_REF = 10  AND DOC_ISPOSTED = 0 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UCMD_SETNO = "+ m_int_SetNo
					+" AND UCMD_METERCATEGORY = "+ m_int_Category
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category

					+" AND UMRD_CUST_ID_REF = "+m_int_CustID
					//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') > " + pbl_PreviousMonthMRDate
					//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+ pbl_CurrentMonthMRDate;
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";

		str_query = "  SELECT UCMD_MULTIPLYINGFACTOR "
			+" FROM TBL_METERDETAILS_MU_DATAENTRY "
			+" WHERE UCMD_DOC_ID_REF = "+ m_Doc_ID
			+" AND UCMD_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX_MU_DATAENTRY WHERE DOC_ID = "+m_Doc_ID+")";



		m_userDoc.prt_vid_setQuery(str_query);
//		System.out.println("query By Najib "+str_query);
		try
		{
			m_flt_NewMeterMF = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
//			e.printStackTrace();
		}

		return m_flt_NewMeterMF;
	}


	private int prv_int_getNewMeterResetNo()
	{
		if (m_int_Category == 3)
		{
			str_query = "  SELECT UCMD_RESETNO "
						+" FROM TBL_MRMETERDETAIL_MU_DATAENTRY "
						+" INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_ID = UMRMD_UMRD_ID_REF "
						+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
						+" INNER JOIN TBL_METERDETAILS_MU_DATAENTRY ON DOC_ID = UCMD_DOC_ID_REF AND UCMD_VERSION = DOC_CURRENTVERSION "
						+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
						+" WHERE DOC_DOCT_ID_REF = 36 "
						+" AND DOC_DOCS_ID_REF = 10  AND DOC_ISPOSTED = 0 "
						+" AND BILLCYC_ISCURRENT = 1 "

						+" AND UCMD_SETNO = "+ m_int_SetNo
						+" AND UCMD_METERCATEGORY = "+ m_int_Category

						+" AND UMRMD_SETNO = "+ m_int_SetNo
						+" AND UMRMD_METERCATEGORY = "+ m_int_Category
						+" AND UMRD_CUST_ID_REF = "+m_int_CustID
						//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') > " + pbl_PreviousMonthMRDate
						//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+ pbl_CurrentMonthMRDate;
						+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";

			str_query = "  SELECT UCMD_RESETNO "
				+" FROM TBL_METERDETAILS_MU_DATAENTRY "
				+" WHERE UCMD_DOC_ID_REF = "+ m_Doc_ID
				+" AND UCMD_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX_MU_DATAENTRY WHERE DOC_ID = "+m_Doc_ID+")";

			m_userDoc.prt_vid_setQuery(str_query);
//			System.out.println("query By Najib "+str_query);
			try
			{
				m_int_ResetNo = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
	//			e.printStackTrace();
			}
		}
		return m_int_ResetNo;
	}
	public int pbl_int_getUnitsToBeBilled()
	{

		str_query = "  SELECT SUM(UMRMD_UNITSTOBEBILLED) "
					+" FROM TBL_MRMETERDETAIL_MU_DATAENTRY "
					+" INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 36 "
					+" AND DOC_DOCS_ID_REF = 10  AND DOC_ISPOSTED = 0 "
					//+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND UMRD_CUST_ID_REF = "+m_int_CustID;
					//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') > " + pbl_PreviousMonthMRDate
					//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+ pbl_CurrentMonthMRDate;
					//+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";

		m_userDoc.prt_vid_setQuery(str_query);
//		System.out.println("query By Najib "+str_query);
		try
		{
			m_int_UnitsToBeBilled = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
//			e.printStackTrace();
		}
		return m_int_UnitsToBeBilled;
	}

	private float prv_flt_getUnitsAdvanced()
	{

		str_query = "  SELECT CASE WHEN UMRMD_METERCATEGORY = 3 THEN  MAX(UMRMD_UNITSADVANCED * UMRMD_MULTIPLYINGFACTOR) ELSE SUM(UMRMD_UNITSADVANCED) END  "
					+" FROM TBL_MRMETERDETAIL_MU_DATAENTRY "
					+" INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
//					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 36 "
					+" AND DOC_DOCS_ID_REF = 10  AND DOC_ISPOSTED = 0 "
					//+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+m_int_Category
					+" AND UMRD_CUST_ID_REF = "+m_int_CustID
					//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') > " + pbl_PreviousMonthMRDate
					//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+ pbl_CurrentMonthMRDate
					+" AND DOC_BILLCYC_ID_REF >= (SELECT BILLCYC_ID-1  FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)"
					+" Group By UMRMD_METERCATEGORY ";

		m_userDoc.prt_vid_setQuery(str_query);
//		System.out.println("query By Najib "+str_query);
		try
		{
			m_flt_UnitsAdvanced = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
//			e.printStackTrace();
		}
		return m_flt_UnitsAdvanced;
	}

	public float pbl_flt_getNewMeterInitialMR()
	{

		str_query = "  SELECT UCMD_PRESENTREADING "
					+" FROM TBL_MRMETERDETAIL_MU_DATAENTRY "
					+" INNER JOIN TBL_MRDETAIL_MU_DATAENTRY ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX_MU_DATAENTRY ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_METERDETAILS_MU_DATAENTRY ON DOC_ID = UCMD_DOC_ID_REF AND UCMD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 36 "
					+" AND DOC_DOCS_ID_REF = 10  AND DOC_ISPOSTED = 0 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UCMD_SETNO = "+ m_int_SetNo
					+" AND UCMD_METERCATEGORY = "+ m_int_Category

					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND UMRD_CUST_ID_REF = "+m_int_CustID
					//+" AND TO_CHAR(DOC_EXECUTIONDATE,'YYYYMMDD') > " + pbl_PreviousMonthMRDate
					//+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= "+ pbl_CurrentMonthMRDate;
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";

		str_query = "  SELECT UCMD_PRESENTREADING "
			+" FROM TBL_METERDETAILS_MU_DATAENTRY "
			+" WHERE UCMD_DOC_ID_REF = "+ m_Doc_ID
			+" AND UCMD_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX_MU_DATAENTRY WHERE DOC_ID = "+m_Doc_ID+")";

		m_userDoc.prt_vid_setQuery(str_query);
//		System.out.println("query By Najib "+str_query);
		try
		{
			m_flt_NewMeterInitialMR = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
//			e.printStackTrace();
		}

		return m_flt_NewMeterInitialMR;
	}



}//end of class cls_MeterReplacementData


class cls_DissconnectedCustomer
{
	private int m_int_UnitsToBeBilled = -1;
	private float m_flt_UnitsAdvance=-1;
	private float m_flt_FinalMR=-1;
	private int m_int_MeterStatus=-1;

	private int m_int_BillingDocID;
	private int m_int_SetNo;
	private int m_int_Category;
	private int m_int_CustID;
	private int m_Doc_ID;

	String str_query;
	pbl_cls_Document m_userDoc = new pbl_cls_Document();


	public cls_DissconnectedCustomer(int p_int_custID)//int p_int_conNo, int p_int_setNo)
	{

	}
	public cls_DissconnectedCustomer(int p_int_custID, int p_int_setNo, int p_int_category, int p_int_BillingDocID)
	{
		m_int_CustID =  p_int_custID;
		m_int_SetNo = p_int_setNo;
		m_int_Category = p_int_category;
		m_int_BillingDocID = p_int_BillingDocID;

		 str_query = "SELECT MAX(DOC_ID) "
			 		+" FROM TBL_DOC_INDEX_MU_DATAENTRY "
			 		+" INNER JOIN TBL_DOC_ENTITIES_MU_DATAENTRY ON DOCE_DOC_ID_REF = DOC_ID "
			 		+" WHERE DOC_DOCT_ID_REF = 34  "
			 		+" AND DOC_DOCS_ID_REF = 10  "
			 		+" AND UMRD_CUST_ID_REF =   "+ m_int_CustID;

		 m_userDoc.prt_vid_setQuery(str_query);
			try
			{
				m_Doc_ID = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
			}
			catch(Exception e)
			{
				e.printStackTrace();
			}
		m_int_UnitsToBeBilled=pbl_int_getUnitsToBeBilled();

		m_flt_FinalMR = prv_flt_getFinalMR();

		m_flt_UnitsAdvance = prv_flt_getAdvanceUnits();

		m_int_MeterStatus = prv_int_getMS();




	}

	public boolean pbl_bln_isDCODataExist()
	{
		if (m_int_UnitsToBeBilled == -1 || m_flt_UnitsAdvance == -1 || m_flt_FinalMR == -1 || m_int_MeterStatus == -1)
			return false;
		else
			return true;
	}

	public int pbl_int_getU2BB()
	{
		return m_int_UnitsToBeBilled;
	}

	public float pbl_flt_getMR()
	{
		return m_flt_FinalMR;
	}
	public float pbl_flt_getAdvanceUnits()
	{
		return m_flt_UnitsAdvance;
	}
	public int pbl_int_getMS()
	{
		return m_int_MeterStatus;
	}
	private int prv_int_getMS()
	{
		str_query = "  SELECT UMRMD_METERSTATUS  "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					//+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					//+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE UMRD_DOC_ID_REF = " + m_Doc_ID
					//"DOC_DOCT_ID_REF = 34 "
					//+" AND DOC_DOCS_ID_REF = 10 "
					//+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category;
					//+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
					/*+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
					*/

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_int_MeterStatus = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		return m_int_MeterStatus;
	}


	public int pbl_int_getUnitsToBeBilled()
	{
		str_query = "  SELECT UMRMD_UNITSTOBEBILLED  "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					//+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					//+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE UMRD_DOC_ID_REF = " + m_Doc_ID
					//"DOC_DOCT_ID_REF = 34 "
					//+" AND DOC_DOCS_ID_REF = 10 "
					//+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category;
					//+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
				/*	+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
             */

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_int_UnitsToBeBilled = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		return m_int_UnitsToBeBilled;
	}

	private float prv_flt_getFinalMR()
	{

		str_query = "  SELECT UMRMD_PRESENTREADING "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					//+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					//+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE UMRD_DOC_ID_REF = " + m_Doc_ID
					//"DOC_DOCT_ID_REF = 34 "
					//+" AND DOC_DOCS_ID_REF = 10 "
					//+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category;
					//+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
				/*	+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
              */

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_flt_FinalMR = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}

		return m_flt_FinalMR;
	}

	private float prv_flt_getAdvanceUnits()
	{


		str_query = "  SELECT UMRMD_UNITSADVANCED  "
						+" FROM TBL_MRMETERDETAIL "
						+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
						//+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
						//+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
						+" WHERE UMRD_DOC_ID_REF = " + m_Doc_ID
						//"DOC_DOCT_ID_REF = 34 "
						//+" AND DOC_DOCS_ID_REF = 10 "
						//+" AND BILLCYC_ISCURRENT = 1 "
						+" AND UMRD_CUST_ID_REF = " + m_int_CustID
						+" AND UMRMD_SETNO = "+ m_int_SetNo
						+" AND UMRMD_METERCATEGORY = "+ m_int_Category;
						//+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
					/*	+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
												+" FROM TBL_BILLINGSCHEDULEDETAIL  "
												+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
												+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
												+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
												+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
						+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
												+" FROM TBL_BILLINGSCHEDULEDETAIL  "
												+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
												+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
												+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
												+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
				*/

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_flt_UnitsAdvance = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}

		return m_flt_UnitsAdvance;
	}

}//end of class cls_DissconnectedCustomer


class cls_ERODissconnectedCustomer
{
	private int m_int_UnitsToBeBilled = -1;
	private float m_flt_UnitsAdvance=-1;
	private float m_flt_FinalMR=-1;
	private int m_int_MeterStatus=-1;

	private int m_int_BillingDocID;
	private int m_int_SetNo;
	private int m_int_Category;
	private int m_int_CustID;

	String str_query;
	pbl_cls_Document m_userDoc = new pbl_cls_Document();


	public cls_ERODissconnectedCustomer(int p_int_custID)//int p_int_conNo, int p_int_setNo)
	{

	}
	public cls_ERODissconnectedCustomer(int p_int_custID, int p_int_setNo, int p_int_category, int p_int_BillingDocID)
	{
		m_int_CustID =  p_int_custID;
		m_int_SetNo = p_int_setNo;
		m_int_Category = p_int_category;
		m_int_BillingDocID = p_int_BillingDocID;


		m_int_UnitsToBeBilled=pbl_int_getUnitsToBeBilled();
		m_flt_FinalMR = prv_flt_getFinalMR();
		m_flt_UnitsAdvance = prv_flt_getAdvanceUnits();
		m_int_MeterStatus = prv_int_getMS();


	}
	public boolean pbl_bln_isERODCODataExist()
	{
		if (m_int_UnitsToBeBilled == -1 || m_flt_UnitsAdvance == -1 || m_flt_FinalMR == -1 || m_int_MeterStatus == -1)
			return false;
		else
			return true;
	}

	public int pbl_int_getU2BB()
	{
		return m_int_UnitsToBeBilled;
	}
	public float pbl_flt_getMR()
	{
		return m_flt_FinalMR;
	}
	public float pbl_flt_getAdvanceUnits()
	{
		return m_flt_UnitsAdvance;
	}
	public int pbl_int_getMS()
	{
		return m_int_MeterStatus;
	}



	private int prv_int_getMS()
	{
		str_query = "  SELECT UMRMD_METERSTATUS  "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 37 "
					+" AND DOC_DOCS_ID_REF = 10 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
			/*  	+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
           */
		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_int_MeterStatus = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		return m_int_MeterStatus;
	}

	public int pbl_int_getUnitsToBeBilled()
	{

		str_query = "  SELECT CASE WHEN UMRMD_METERCATEGORY = 3 THEN  MAX(UMRMD_UNITSADVANCED) ELSE SUM(UMRMD_UNITSTOBEBILLED) END "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 37 "
					+" AND DOC_DOCS_ID_REF = 10 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
	/*				+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
	*/

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_int_UnitsToBeBilled = Integer.parseInt(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		return m_int_UnitsToBeBilled;
	}

	private float prv_flt_getFinalMR()
	{

		str_query = "  SELECT UMRMD_PRESENTREADING "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 37 "
					+" AND DOC_DOCS_ID_REF = 10 "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
//					+" AND UMRMD_UNITSTOBEBILLED = 0 "
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
/*					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";
*/

		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_flt_FinalMR = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}

		return m_flt_FinalMR;
	}

	private float prv_flt_getAdvanceUnits()
	{

		str_query = "  SELECT UMRMD_UNITSADVANCED "
					+" FROM TBL_MRMETERDETAIL "
					+" INNER JOIN TBL_MRDETAIL ON UMRD_ID = UMRMD_UMRD_ID_REF "
					+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UMRD_DOC_ID_REF AND UMRD_VERSION = DOC_CURRENTVERSION "
					+" INNER JOIN TBL_MD_BILLINGCYCLES ON BILLCYC_ID = DOC_BILLCYC_ID_REF "
					+" WHERE DOC_DOCT_ID_REF = 37 "
					+" AND DOC_DOCS_ID_REF = 10  "
					+" AND BILLCYC_ISCURRENT = 1 "
					+" AND UMRD_CUST_ID_REF = " + m_int_CustID
//					+" AND UMRMD_UNITSTOBEBILLED = 0 "
					+" AND UMRMD_SETNO = "+ m_int_SetNo
					+" AND UMRMD_METERCATEGORY = "+ m_int_Category
					+" AND DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF  FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" )";
				/*	+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') > (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF - 1 FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) "
					+" AND TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') <= (SELECT TO_CHAR(UBSD_MRDATE,'YYYYMMDD')  "
											+" FROM TBL_BILLINGSCHEDULEDETAIL  "
											+" INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = UBSD_DOC_ID_REF AND UBS_VERSION = UBSD_VERSION "
											+" INNER JOIN TBL_DOC_INDEX ON DOC_ID = UBSD_DOC_ID_REF AND DOC_CURRENTVERSION = UBSD_VERSION "
											+" WHERE DOC_BILLCYC_ID_REF = (SELECT DOC_BILLCYC_ID_REF FROM TBL_DOC_INDEX WHERE DOC_ID = "+m_int_BillingDocID+" ) "
											+" AND UBSD_B_ID_REF = (SELECT CUST_B_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "+m_int_CustID+" )) ";

				*/
		m_userDoc.prt_vid_setQuery(str_query);
		try
		{
			m_flt_UnitsAdvance = Float.parseFloat(m_userDoc.pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}

		return m_flt_UnitsAdvance;
	}


}//end of class cls_ERODissconnectedCustomer
