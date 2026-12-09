package com.example.reserveslate.business;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "reserve-slate.business.display-name=Test Workshop",
        "reserve-slate.business.time-zone=Europe/Paris"
})
@AutoConfigureMockMvc
class BusinessControllerTests {

    @Test
    void returnsTheConfiguredBusiness(@Autowired MockMvc mvc) throws Exception {
        mvc.perform(get("/api/business"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"displayName":"Test Workshop","timeZone":"Europe/Paris"}
                        """, STRICT));
    }
}