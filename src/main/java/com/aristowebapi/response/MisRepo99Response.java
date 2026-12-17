package com.aristowebapi.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class MisRepo99Response {
	
	private String branch;
	private String hq;
	private double grossSales;
	private double saleNoBonus;
	private double regBonusSale;
	private double splBonusSale;
	private double splRateSale;
	private double depNoBonusPer;
	private double depRegBonusPer;
	private double depSplBonusPer;
	private double depSplRatePer;
	
	private int color;
	

}
