package com.projectpilot.service.ai;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.SearchResults;
import io.milvus.param.ConnectParam;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class MilvusService {

    @Value("${ai.milvus.host}")
    private String host;

    @Value("${ai.milvus.port}")
    private int port;

    @Value("${ai.milvus.collection}")
    private String collectionName;

    private MilvusServiceClient milvusClient;

    @PostConstruct
    public void init() {
        try {
            ConnectParam connectParam = ConnectParam.newBuilder()
                    .withHost(host)
                    .withPort(port)
                    .build();
            milvusClient = new MilvusServiceClient(connectParam);
            log.info("Milvus 连接成功: {}:{}", host, port);
        } catch (Exception e) {
            log.warn("Milvus 连接失败，AI 建议功能将不可用: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void destroy() {
        if (milvusClient != null) {
            milvusClient.close();
        }
    }

    /**
     * 根据客户 ID 检索相似案例（大客户项目）
     */
    public List<CaseResult> searchByClientId(List<Float> queryVector, Long clientId, int topK) {
        if (milvusClient == null) {
            return new ArrayList<>();
        }

        String filter = String.format("client_id == %d", clientId);
        return search(queryVector, filter, topK);
    }

    /**
     * 根据项目类型检索相似案例（通用项目）
     */
    public List<CaseResult> searchByProjectType(List<Float> queryVector, String projectType, int topK) {
        if (milvusClient == null) {
            return new ArrayList<>();
        }

        if (projectType == null || !projectType.matches("^[a-zA-Z0-9_\\-\\u4e00-\\u9fa5]+$")) {
            log.warn("非法的 projectType 参数: {}", projectType);
            return new ArrayList<>();
        }

        String filter = String.format("project_type == \"%s\"", projectType);
        return search(queryVector, filter, topK);
    }

    private List<CaseResult> search(List<Float> queryVector, String filter, int topK) {
        List<CaseResult> results = new ArrayList<>();

        try {
            SearchParam searchParam = SearchParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withMetricType(MetricType.COSINE)
                    .withOutFields(Arrays.asList("case_id", "case_text", "client_id", "project_type"))
                    .withTopK(topK)
                    .withVectors(List.of(queryVector))
                    .withVectorFieldName("embedding")
                    .withExpr(filter)
                    .build();

            R<SearchResults> response = milvusClient.search(searchParam);

            if (response.getStatus() == R.Status.Success.getCode()) {
                SearchResultsWrapper wrapper = new SearchResultsWrapper(response.getData().getResults());
                List<SearchResultsWrapper.IDScore> scores = wrapper.getIDScore(0);

                for (int i = 0; i < scores.size(); i++) {
                    SearchResultsWrapper.IDScore score = scores.get(i);
                    CaseResult caseResult = new CaseResult();
                    caseResult.setCaseId(String.valueOf(score.getLongID()));
                    caseResult.setScore(score.getScore());

                    // 获取字段值
                    Object caseText = wrapper.getFieldData("case_text", 0).get(i);
                    caseResult.setCaseText(caseText != null ? caseText.toString() : "");

                    results.add(caseResult);
                }
            } else {
                log.error("Milvus 检索失败: {}", response.getMessage());
            }
        } catch (Exception e) {
            log.error("Milvus 检索异常", e);
        }

        return results;
    }

    @lombok.Data
    public static class CaseResult {
        private String caseId;
        private String caseText;
        private float score;
    }
}
