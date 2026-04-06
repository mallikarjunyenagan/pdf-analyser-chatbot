package com.my.chatbot.controllers;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;
import org.springframework.ai.vectorstore.SearchRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class AiChatController {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    private String prompt = """
            Your task is to answer the questions. Use the information from the DOCUMENTS
            section to provide accurate answers. If unsure or if the answer isn't found in the DOCUMENTS section, 
            simply state that you don't know the answer.
                        
            QUESTION:
            {input}
                        
            DOCUMENTS:
            {documents}
                        
            """;

    public AiChatController(ChatClient.Builder chatClientBuilder, ChatMemory chatMemory, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.defaultAdvisors(PromptChatMemoryAdvisor.builder(chatMemory).build()).build();
    }

    @RequestMapping("/{entity}")
    String dynamicApiAll(@PathVariable String entity) {
        PromptTemplate pt = new PromptTemplate("""
                Generate a list of {entity} with random values with basic info about them in separated fields.
                The number of fields can't be lower than 4 and higher than 7. Additionally each object in the list should contain an auto-incremented id field.
                Do not include any explanations or additional text.
                """);
        Prompt p = pt.create(Map.of("entity", entity));

        return this.chatClient.prompt(p).call().content();
    }

    @RequestMapping("/{entity}/{id}")
    String dynamicApiById(@PathVariable String entity, @PathVariable String id) {
        PromptTemplate pt = new PromptTemplate("""
                Find and return the object with id {id} in a current list of {entity}.
                """);
        Prompt p = pt.create(Map.of("entity", entity, "id", id));
        return this.chatClient.prompt(p).call().content();
    }

    @GetMapping("/")
    public String simplify(@RequestParam(value = "question",
            defaultValue = "List all the Articles in the Indian Constitution")
                           String question) {

        PromptTemplate promptTemplate
                = new PromptTemplate(prompt);
        promptTemplate.add("input", question);
        promptTemplate.add("documents", findSimilarData(question));

        return this.chatClient.prompt(promptTemplate.render()).call().content();
    }

    private String findSimilarData(String question) {
        List<Document> documents =
                vectorStore.similaritySearch(SearchRequest.builder()
                        .query(question)
                        .topK(5).build());

        return documents.stream()
                .map(Document::getText) // Try .getText() if .getContent() fails
                .collect(Collectors.joining("\n"));

    }
}
