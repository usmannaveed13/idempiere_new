package com.lesco.process.process.cm;


import org.compiere.process.*;
import org.compiere.util.*;
import java.util.*;


//org.compiere.apps.cm.pbl_cls_BatchWisePreEnterGenerator
public class pbl_cls_BatchWisePreEnterGenerator extends SvrProcess
{
	/** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo (RtnError, StartWindowFromProcess, refresh / close) */
	protected String doIt() throws Exception
	{
		return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
	}

	CmProcessInfo m_pi_ProcessInfo;
	private Integer m_int_UserID;
	private Integer m_int_OU_ID;
	protected void prepare()
	{
	}
	protected String legacyDoIt() throws Exception
	{
		System.out.println("Process is called from Batch Wise MR Preenter Generator");
		//CmProcessInfo pi=p.getProcessInfo();
		m_pi_ProcessInfo = new CmProcessInfo(getProcessInfo()); // iDempiere: was getProcessInfo()
		m_int_UserID = m_pi_ProcessInfo.getAD_User_ID();
		m_int_OU_ID = m_pi_ProcessInfo.getAD_Org_ID();
		int int_recID=m_pi_ProcessInfo.getRecord_ID();
		int int_pid=m_pi_ProcessInfo.getAD_Process_ID();
		System.out.println("The process ID"+int_pid);
		String str_query = "";
		pbl_cls_CMDocument m_obj_UserDoc = new pbl_cls_CMDocument();
		int int_BatchNo = 0;
		int int_billcyc_id = 0;
		
		str_query = " SELECT NVL(MR_CP_B_ID_REF,0)||'_'||NVL(MR_CP_BILLCYC_ID_REF,0) FROM MR_BWISE_PREENTER_TAB1 WHERE MR_CP_TAB1_ID = "+int_recID;
		System.out.println("******* str_query = "+str_query);
		m_obj_UserDoc.prt_vid_setQuery(str_query);
		str_query = m_obj_UserDoc.pbl_bln_executeQuery(1);
		StringTokenizer strTkn = new StringTokenizer(str_query, "_");
		try
		{int_BatchNo=Integer.parseInt(strTkn.nextToken());}
		catch(Exception e){int_BatchNo = 0;}
		try
		{int_billcyc_id=Integer.parseInt(strTkn.nextToken());}
		catch(Exception e){int_billcyc_id = 0;}
		System.out.println("int_billcyc_id is  "+int_billcyc_id);
		
		System.out.println("{ ? = call FNC_GENRATE_MR_PREENTER_BWISE ("+int_BatchNo+","+int_billcyc_id+","+int_recID+") }");
		String str_return = m_obj_UserDoc.pbl_str_StartTransaction_Fnc_ReturnString("{ ? = call FNC_GENRATE_MR_PREENTER_BWISE("+int_BatchNo+","+int_billcyc_id+","+int_recID+") }"); 
		if(!str_return.equals("1"))
		{ 
			System.out.println("MR not Reconcile");
			return "RtnError: MR Pre-enter Generation Failure";
		}
		return "MR Pre-enter Generated Successfully";
		
		}

}
