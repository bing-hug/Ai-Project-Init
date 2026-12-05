package com.annualmeeting.service.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AnnualMeetingsControllerTests {

    @Test
    void postWithoutBodyDispatchesInsteadOfAmbiguousMapping() throws Exception {
        ApiRouter router = mock(ApiRouter.class);
        when(router.dispatch(any(), any(), any(), any(), any(), any()))
                .thenReturn(Map.of("removed", true));
        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new AnnualMeetingsController(router))
                .build();

        mvc.perform(post("/annual-meetings")
                .param("cmd", "poster")
                .param("mode", "delete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(0));

        verify(router).dispatch(any(), any(), any(), any(), any(), any());
    }
}
