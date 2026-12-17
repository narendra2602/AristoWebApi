package com.aristowebapi.service;

import com.aristowebapi.request.SchemeSalesRequest;
import com.aristowebapi.response.ApiResponse;
import com.aristowebapi.response.MisRepo99Response;

public interface MisRepo99Service {
	
	ApiResponse<MisRepo99Response> getMisRepo99(SchemeSalesRequest request);

}
