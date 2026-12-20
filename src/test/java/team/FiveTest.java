package team;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.*;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static team.Five.Role.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE,properties="spring.ai.model.chat=none")
class FiveTest {
    @MockitoBean ChatModel model;
    @MockitoBean Sources sources;
    @Autowired Five team;
    @Test void routing() throws Exception {
        when(model.getOptions()).thenReturn(org.springframework.ai.chat.prompt.ChatOptions.builder().build());
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("example")))));
        when(sources.news()).thenReturn("public headline");
        when(sources.jobs()).thenReturn("sample job");
        when(sources.inbox()).thenReturn("private mail");
        for(var role:Five.Role.values()){
            team.execute(role,role==developer?"review code":"");
            assertEquals("Done",team.state.get(role));
            assertTrue(team.read(role).contains("example"));
        }
        verify(model).call(argThat((Prompt p)->p.getContents().contains("public brief: example")&&!p.getContents().contains("private mail")));
        assertEquals(5,team.cards("localhost:8787").size());
    }
    @Test void guards(){
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->team.run("localhost:8787",developer,""));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->team.cards("outside.test"));
    }
    @Test void filter() throws Exception {
        var data=new JsonMapper().readTree("""
         [{"title":"Senior Java","candidate_required_location":"India"},
          {"title":"JavaScript","candidate_required_location":"India"},
          {"title":"Java Developer","candidate_required_location":"USA"}]
         """);
        assertEquals("Source: Remotive\nSenior Java |  | India |  | ",Sources.selectJobs(data));
    }
}
