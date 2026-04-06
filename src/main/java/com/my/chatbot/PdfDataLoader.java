package com.my.chatbot;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class PdfDataLoader {

    private static final Logger log = LoggerFactory.getLogger(PdfDataLoader.class);
    private final VectorStore vectorStore;

    @Value("classpath:/India_Constitution.pdf")
    private Resource pdfResource;
    private final JdbcClient jdbcClient;

    public PdfDataLoader(VectorStore vectorStore, JdbcClient jdbcClient){
        this.jdbcClient = jdbcClient;
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void init() {
        Integer count = jdbcClient.sql("select COUNT(*) from vector_store")
                .query(Integer.class).single();
        log.info("No of Records in the PG Vector Store = {}", count);

        if (count == 0) {
            log.info("loading Pdf data into the vector store");
            // pdf need to be loaded as chunks into db, so config is needed
            PdfDocumentReaderConfig config = PdfDocumentReaderConfig
                    .builder().withPagesPerDocument(1).build();
            //Pdf reader
            PagePdfDocumentReader reader = new PagePdfDocumentReader(pdfResource, config);

            //now chunks should be tokenized
            // Recommended Replacement
            TokenTextSplitter splitter = TokenTextSplitter.builder()
                    .withChunkSize(400)
                    .withMinChunkSizeChars(175)
                    .withMinChunkLengthToEmbed(5)
                    .withMaxNumChunks(10000)
                    .withKeepSeparator(true)
                    .build();
            //now load into vector store
            vectorStore.accept(splitter.apply(reader.get()));
            log.info("Application is ready to serve the requests");

        }
    }
}
