package com.lesco.process.process.cm;

import java.util.StringTokenizer;

import org.compiere.process.*;

//org.compiere.apps.cm.pbl_cls_CreateProvisionalMRDocs
public class pbl_cls_CreateProvisionalMRDocs extends SvrProcess//Change Of Billing Cycle Statemanager
{
	/** iDempiere: Compiere doIt is legacyDoIt; its result is converted by CmProcessInfo */
	protected String doIt() throws Exception
	{
		return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
	}

	int m_int_recID;
	int m_int_pid=0;

	CmProcessInfo m_pi; // iDempiere: was ProcessInfo
	String str_query;
	int m_int_BillcycID=0, m_int_DivisionID=0;
	pbl_cls_Document m_userDoc = new pbl_cls_Document(); 


protected void prepare()
{}


protected String legacyDoIt() throws Exception
{
	System.out.println("&&&&&&&&&&&____________JAVED____________________");
	m_pi= new CmProcessInfo(getProcessInfo()); // iDempiere: was getProcessInfo()
	m_int_recID=getRecord_ID();
	m_int_pid= m_pi.getAD_Process_ID();
	m_int_recID=getRecord_ID();
	
	str_query = "SELECT NVL(BILLCYC_ID,0) ||'_'||NVL(DIV_ID,0) FROM CREATE_PROV_MR_TAB1 WHERE TAB1_ID = "+m_int_recID;
	m_userDoc.prt_vid_setQuery(str_query);
	str_query = m_userDoc.pbl_bln_executeQuery(1);
	StringTokenizer strTkn = new StringTokenizer(str_query, "_");
	try
	{
		m_int_BillcycID = Integer.parseInt(strTkn.nextToken());
	}
	catch(Exception ex){m_int_BillcycID=0;}
	
	try
	{
		m_int_DivisionID = Integer.parseInt(strTkn.nextToken());
	}
	catch(Exception ex){m_int_DivisionID = 0;}
	System.out.println("Billing Cycle ID = "+m_int_BillcycID);
	System.out.println("Division ID = "+m_int_DivisionID);
	if(m_int_BillcycID > 0 && m_int_DivisionID > 0)
	{
		if (! m_userDoc.pbl_bln_StartTransaction())
		{
			return "rtnError: Provisional MR Document Creation Failure";
		}
		System.out.println("{ ? = call FNC_CREATE_MR_DOCS("+m_int_recID+","+m_int_BillcycID+","+m_int_DivisionID+") }");
		if(!m_userDoc.pbl_bln_StartTransaction_CS("{ ? = call FNC_CREATE_MR_DOCS("+m_int_recID+","+m_int_BillcycID+","+m_int_DivisionID+") }"))
		{ 
			m_userDoc.pbl_bln_RollbackTransaction(); 
			return "rtnError: Provisional MR Document Creation Failure"; 
		}
		
		if(m_userDoc.pbl_bln_CommitTransaction())
	 	{
			System.out.println("Billing Saved");
	 		System.out.println("CommitTransaction");
	 		return "Provisonal Documents Successfully Created";
	 	}
	}
		return "rtnError: Please Select Billing Cycle and Division";
}

}
