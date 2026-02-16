package com.jc.xiangqi.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.jc.xiangqi.entity.Game;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@ConditionalOnProperty(name = "elasticsearch.enabled", havingValue = "true")
public class GameSearchService {

    private static final String INDEX_NAME = "xiangqi_games";

    @Autowired
    private ElasticsearchClient esClient;

    @PostConstruct
    public void init() {
        try {
            boolean exists = esClient.indices().exists(e -> e.index(INDEX_NAME)).value();
            if (!exists) {
                createIndex();
            }
            log.info("Elasticsearch index '{}' ready", INDEX_NAME);
        } catch (Exception e) {
            log.error("Failed to initialize Elasticsearch index: {}", e.getMessage());
        }
    }

    private void createIndex() throws IOException {
        esClient.indices().create(c -> c
                .index(INDEX_NAME)
                .mappings(m -> m
                        .properties("id", p -> p.long_(l -> l))
                        .properties("userId", p -> p.long_(l -> l))
                        .properties("title", p -> p.text(t -> t.analyzer("standard")))
                        .properties("redPlayer", p -> p.text(t -> t.analyzer("standard")))
                        .properties("blackPlayer", p -> p.text(t -> t.analyzer("standard")))
                        .properties("event", p -> p.text(t -> t.analyzer("standard")))
                        .properties("comment", p -> p.text(t -> t.analyzer("standard")))
                        .properties("result", p -> p.keyword(k -> k))
                        .properties("isPublic", p -> p.boolean_(b -> b))
                        .properties("createdAt", p -> p.date(d -> d))
                )
        );
    }

    public void indexGame(Game game) {
        try {
            esClient.index(i -> i
                    .index(INDEX_NAME)
                    .id(String.valueOf(game.getId()))
                    .document(game)
            );
            log.debug("Indexed game: {}", game.getId());
        } catch (Exception e) {
            log.error("Failed to index game {}: {}", game.getId(), e.getMessage());
        }
    }

    public void deleteGame(Long gameId) {
        try {
            esClient.delete(d -> d
                    .index(INDEX_NAME)
                    .id(String.valueOf(gameId))
            );
            log.debug("Deleted game from index: {}", gameId);
        } catch (Exception e) {
            log.error("Failed to delete game {} from index: {}", gameId, e.getMessage());
        }
    }

    public List<Game> search(Long userId, String keyword, int from, int size) {
        List<Game> results = new ArrayList<>();
        
        try {
            Query query = Query.of(q -> q
                    .bool(b -> b
                            .must(m -> m
                                    .term(t -> t
                                            .field("userId")
                                            .value(userId)
                                    )
                            )
                            .should(s -> s
                                    .multiMatch(mm -> mm
                                            .query(keyword)
                                            .fields("title^3", "redPlayer^2", "blackPlayer^2", "event", "comment")
                                    )
                            )
                            .minimumShouldMatch("1")
                    )
            );

            SearchResponse<Game> response = esClient.search(s -> s
                            .index(INDEX_NAME)
                            .query(query)
                            .from(from)
                            .size(size),
                    Game.class
            );

            for (Hit<Game> hit : response.hits().hits()) {
                if (hit.source() != null) {
                    results.add(hit.source());
                }
            }
        } catch (Exception e) {
            log.error("Search failed: {}", e.getMessage());
        }

        return results;
    }

    public long countSearchResults(Long userId, String keyword) {
        try {
            Query query = Query.of(q -> q
                    .bool(b -> b
                            .must(m -> m
                                    .term(t -> t
                                            .field("userId")
                                            .value(userId)
                                    )
                            )
                            .should(s -> s
                                    .multiMatch(mm -> mm
                                            .query(keyword)
                                            .fields("title", "redPlayer", "blackPlayer", "event", "comment")
                                    )
                            )
                            .minimumShouldMatch("1")
                    )
            );

            CountResponse response = esClient.count(c -> c
                    .index(INDEX_NAME)
                    .query(query)
            );

            return response.count();
        } catch (Exception e) {
            log.error("Count search failed: {}", e.getMessage());
            return 0;
        }
    }
}
