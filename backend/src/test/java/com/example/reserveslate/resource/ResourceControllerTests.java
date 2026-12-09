package com.example.reserveslate.resource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ResourceControllerTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsAnEmptyArrayForAnEmptyCatalog() throws Exception {
        mvc.perform(get("/api/resources"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]", STRICT));
    }

    @Test
    @Transactional
    void listsResourcesInKeyOrder(@Autowired JdbcClient jdbc) throws Exception {
        jdbc.sql("""
                INSERT INTO bookable_resource (resource_key, display_name)
                VALUES ('room-b', 'Cedar Room'), ('room-a', 'Maple Room')
                """).update();

        mvc.perform(get("/api/resources"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"resourceKey": "room-a", "displayName": "Maple Room"},
                          {"resourceKey": "room-b", "displayName": "Cedar Room"}
                        ]
                        """, STRICT));
    }
}