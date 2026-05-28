package com.projectpilot.service;

import com.projectpilot.entity.Activity;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Lead;
import com.projectpilot.entity.Product;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Quote;

import java.util.Map;

public interface SmartTableDataSyncService {

    Map<String, Object> getConfig(Long tableId);

    Map<String, Object> updateConfig(Long tableId, Map<String, Object> payload);

    Map<String, Object> runFullSync(Long tableId);

    void syncActivity(Activity activity);

    void syncProject(Project project);

    void syncLead(Lead lead);

    void syncClient(Client client);

    void syncProduct(Product product);

    void syncQuote(Quote quote);

    void removeSourceRecord(String sourceType, Long sourceId);
}
