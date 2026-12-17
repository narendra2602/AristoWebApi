package com.aristowebapi.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aristowebapi.dto.MisRepo99;
import com.aristowebapi.dto.MktDataDto;

public interface MisRepo99Dao  extends JpaRepository<MktDataDto, Integer> {

	
	@Query(value="CALL scheme_sales_report(:myear,:smon,:emon,:div_code,:depo_code,:item_code);", nativeQuery=true)
	List<MisRepo99> getSchemeSalesReport(@Param("myear") int myear,@Param("smon") int smon,@Param("emon") int emon,
			@Param("div_code") int div_code,@Param("depo_code") int depo_code,
			@Param("item_code") int item_code);

	
	@Query(value = "SELECT concat(pname,',',pack) pname from newmis.prd  where div_code=:div_code and pcode=:pcode", nativeQuery = true)
	String getPname(@Param("div_code") int div_code,@Param("pcode") int pcode);
	
}
