package com.fuelstation360.dealer.service;

import com.fuelstation360.dealer.dto.request.DealerRequest.DealerInput;
import com.fuelstation360.dealer.dto.request.DealerRequest.ProfileInput;
import com.fuelstation360.dealer.dto.response.DealerResponse.CreatedDealer;
import com.fuelstation360.dealer.dto.response.DealerResponse.DealerProfile;

public interface DealerService {
    CreatedDealer create(DealerInput input, long actorId);
    DealerProfile profile(long actorId);
    DealerProfile configure(ProfileInput input, long actorId);
}
