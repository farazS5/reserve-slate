package com.example.reserveslate.resource;

import java.beans.Transient;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.example.reserveslate.business.BusinessSettings.ResourceDefinition;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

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
    
    @Test
    @Transactional
    void reloadingTheCatalogRenamesResourcesAndKeepsRemovedRows(
            @Autowired ResourceCatalogLoader loader,
            @Autowired MockMvc http,
            @Autowired JdbcTemplate jdbc) throws Exception {
    
        loader.apply(List.of(
            new ResourceDefinition("cedar-room", "Cedar Room"),
            new ResourceDefinition("maple-room", "Maple Room")));
    
        var revised = List.of(new ResourceDefinition("maple-room", "Maple Boardroom"));
        loader.apply(revised);
        loader.apply(revised);
    
        http.perform(get("/api/resources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].resourceKey").value("maple-room"))
            .andExpect(jsonPath("$[0].displayName").value("Maple Boardroom"));
    
        assertThat(jdbc.queryForObject(
            "SELECT listed FROM bookable_resource WHERE resource_key = ?",
            Boolean.class, "cedar-room")).isFalse();
    
        loader.apply(List.of());
        http.perform(get("/api/resources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }
    
}