package com.aristowebapi.serviceimpl;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.aristowebapi.constant.AristoWebLogMsgConstant;
import com.aristowebapi.constant.AristoWebMessageConstant;
import com.aristowebapi.dao.MisRepo99Dao;
import com.aristowebapi.dto.MisRepo31;
import com.aristowebapi.dto.MisRepo99;
import com.aristowebapi.request.SchemeSalesRequest;
import com.aristowebapi.response.ApiResponse;
import com.aristowebapi.response.MisRepo31Response;
import com.aristowebapi.response.MisRepo99Response;
import com.aristowebapi.service.MisRepo99Service;

@Service
public class MisRepo99ServiceImpl implements MisRepo99Service{

	Logger logger = LoggerFactory.getLogger(MisRepo31ServiceImpl.class);
	
	@Autowired
	private MisRepo99Dao misRepo99Dao;

	@Autowired
	private AristoWebMessageConstant  aristoWebMessageConstant;
	
	
	private String getTitle(SchemeSalesRequest request,MisRepo99 data)
	{
		StringBuilder title=new StringBuilder();
		String pname="";
		
		if(request.getProductCode()>0)
			pname=misRepo99Dao.getPname(request.getDivCode(), request.getProductCode());
		
		title.append(aristoWebMessageConstant.divisionMap.get(String.valueOf(data.getDiv_code())));
			title.append(" Dependency % "+pname+" To Total Sales From ");

		title.append(data.getSmname());
		title.append(" To ");
		title.append(data.getEmname());
		title.append(" For The Marketing Year - ");
		title.append(request.getMyear());

		return title.toString();

	}

	
	
	
	@Override
	public ApiResponse<MisRepo99Response> getMisRepo99(SchemeSalesRequest request) {
		logger.info(AristoWebLogMsgConstant.MIS_REPO99_SERVICE,"getMisRepo99");
		List<MisRepo99> MisRepo99List=null;
		int size = 0;
		
		  System.out.println(request.getMyear()+" "+request.getSmon()+" "+request.getEmon()+" "+request.getDivCode()+" "+request.getDepoCode()+" "+request.getProductCode());
		MisRepo99List=misRepo99Dao.getSchemeSalesReport(request.getMyear(),request.getSmon(),request.getEmon(),request.getDivCode(),request.getDepoCode()
				,request.getProductCode());
		
		if(request.getRepType()==1)
			request.setProductCode(0);
		
		size = MisRepo99List.size();
		logger.info("size of the data is {}",size);
	
		MisRepo99Response response=null;
	List<MisRepo99Response> saleList = new ArrayList();
	
	
	boolean first=true;
	String title=null;
	ArrayList<String> decimalKeys = new ArrayList<>();
	for (int i=0;i<size;i++)
	{
		MisRepo99 data = MisRepo99List.get(i);
		
		
		if(first)
		{
			title = getTitle(request, data);
			first=false;
			decimalKeys.add("grossSales");
			decimalKeys.add("saleNoBonus");
			decimalKeys.add("regBonusSale");
			decimalKeys.add("splBonusSale");
			decimalKeys.add("splRateSale");
			decimalKeys.add("depNoBonusPer");
			decimalKeys.add("depRegBonusPer");
			decimalKeys.add("depSplBonusPer");
			decimalKeys.add("depSplRatePer");
			
			
		}
		
		response=new MisRepo99Response();

		response.setBranch(data.getCmp_city());
		response.setHq(data.getTer_name());
		
		response.setGrossSales(data.getGross_sales());
		response.setSaleNoBonus(data.getNo_bonus());
		response.setRegBonusSale(data.getReg_bonus());
		response.setSplBonusSale(data.getSpl_bonus());
		response.setSplRateSale(data.getSpl_rate());
		response.setDepNoBonusPer(data.getDep_no_bonus_per());
		response.setDepRegBonusPer(data.getDep_reg_bonus_per());
		response.setDepSplBonusPer(data.getDep_spl_bonus_per());
		response.setDepSplRatePer(data.getDep_spl_rate_per());
		
		response.setColor(0);
		if(data.getCmp_city().contains("Total"))
			response.setColor(1);
			
		saleList.add(response);


	} //end of for loop
	

	ApiResponse<MisRepo99Response> apiResponse = new ApiResponse<>(title!=null?title.toString():"", size,decimalKeys,saleList);
	return apiResponse;

	}

}
