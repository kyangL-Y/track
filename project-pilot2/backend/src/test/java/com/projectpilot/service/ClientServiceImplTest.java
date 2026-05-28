package com.projectpilot.service;

import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Person;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.ClientCommunicationMapper;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.service.impl.ClientServiceImpl;
import com.projectpilot.vo.ClientDetailVO;
import com.projectpilot.vo.ClientInsightVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    private static final Long CURRENT_USER_ID = 7L;

    @Mock private ClientMapper clientMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private QwenService qwenService;
    @Mock private ClientCommunicationMapper clientCommunicationMapper;
    @Mock private PersonMapper personMapper;
    @Mock private AdminAccessService adminAccessService;
    @InjectMocks private ClientServiceImpl clientService;

    @BeforeEach
    void setUp() {
        lenient().when(adminAccessService.hasGlobalAccess(nullable(Long.class))).thenReturn(false);
    }

    private Client mockClient() {
        Client client = new Client();
        client.setId(1L);
        client.setName("Test Client");
        client.setOrganization("Test Org");
        client.setIndustry("IT");
        client.setStrategicLevel("A");
        client.setHealthScore(85);
        client.setUserId(CURRENT_USER_ID);
        client.setCreatorId(CURRENT_USER_ID);
        return client;
    }

    private Person mockPerson(Long id) {
        Person person = new Person();
        person.setId(id);
        person.setName("Legacy Person");
        person.setJobTitle("Consultant");
        person.setEmails(List.of("legacy@example.com"));
        person.setContactNumbers(List.of("13800000000"));
        person.setUserId(CURRENT_USER_ID);
        return person;
    }

    @Test
    void getClientById_success() {
        Client client = mockClient();
        when(clientMapper.selectById(1L)).thenReturn(client);

        Client result = clientService.getClientById(1L, CURRENT_USER_ID);

        assertEquals("Test Client", result.getName());
    }

    @Test
    void getClientById_notFound() {
        when(clientMapper.selectById(99L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(null);

        assertThrows(RuntimeException.class, () -> clientService.getClientById(99L, CURRENT_USER_ID));
    }

    @Test
    void getClientById_fallsBackToLegacyPerson() {
        Person person = mockPerson(13L);
        when(clientMapper.selectById(13L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(person);

        Client result = clientService.getClientById(13L, CURRENT_USER_ID);

        assertEquals(13L, result.getId());
        assertEquals("Legacy Person", result.getName());
        assertEquals(80, result.getHealthScore());
    }

    @Test
    void createClient_success() {
        when(clientMapper.insert(any(Client.class))).thenAnswer(invocation -> {
            Client client = invocation.getArgument(0);
            client.setId(10L);
            return 1;
        });

        ClientDTO dto = new ClientDTO();
        dto.setName("New Client");
        dto.setOrganization("Org");

        Client result = clientService.createClient(dto, CURRENT_USER_ID);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("New Client", result.getName());
        verify(clientMapper).insert(argThat(client ->
                CURRENT_USER_ID.equals(client.getCreatorId())
                        && CURRENT_USER_ID.equals(client.getUserId())
        ));
    }

    @Test
    void createClient_defaultValues() {
        when(clientMapper.insert(any(Client.class))).thenAnswer(invocation -> {
            Client client = invocation.getArgument(0);
            assertEquals(80, client.getHealthScore());
            assertEquals("B", client.getStrategicLevel());
            assertEquals(CURRENT_USER_ID, client.getCreatorId());
            assertEquals(CURRENT_USER_ID, client.getUserId());
            return 1;
        });

        ClientDTO dto = new ClientDTO();
        dto.setName("Client");

        clientService.createClient(dto, CURRENT_USER_ID);
    }

    @Test
    void createClient_requiresCurrentUser() {
        ClientDTO dto = new ClientDTO();
        dto.setName("Client");

        assertThrows(BusinessException.class, () -> clientService.createClient(dto, null));
        verify(clientMapper, never()).insert(any());
    }

    @Test
    void updateClient_success() {
        Client existing = mockClient();
        when(clientMapper.selectById(1L)).thenReturn(existing);
        when(clientMapper.updateById(any(Client.class))).thenReturn(1);

        ClientDTO dto = new ClientDTO();
        dto.setName("Updated");
        dto.setUserId(99L);

        Client result = clientService.updateClient(1L, dto, CURRENT_USER_ID);

        assertEquals(1L, result.getId());
        assertEquals("Updated", result.getName());
        assertEquals(CURRENT_USER_ID, result.getUserId());
        verify(clientMapper).updateById(argThat(client ->
                client.getId().equals(1L)
                        && CURRENT_USER_ID.equals(client.getUserId())
                        && CURRENT_USER_ID.equals(client.getCreatorId())
        ));
    }

    @Test
    void updateClient_notFound() {
        when(clientMapper.selectById(99L)).thenReturn(null);

        ClientDTO dto = new ClientDTO();
        dto.setName("X");

        assertThrows(RuntimeException.class, () -> clientService.updateClient(99L, dto, CURRENT_USER_ID));
    }

    @Test
    void deleteClient_success() {
        when(clientMapper.selectById(1L)).thenReturn(mockClient());
        when(clientMapper.deleteById(1L)).thenReturn(1);

        assertTrue(clientService.deleteClient(1L, CURRENT_USER_ID));
    }

    @Test
    void deleteClient_notFound() {
        when(clientMapper.selectById(99L)).thenReturn(null);

        assertThrows(RuntimeException.class, () -> clientService.deleteClient(99L, CURRENT_USER_ID));
        verify(clientMapper, never()).deleteById(anyLong());
    }

    @Test
    void updateHealthScore_noProjects() {
        Client client = mockClient();
        when(clientMapper.selectById(1L)).thenReturn(client);
        when(projectMapper.selectList(any())).thenReturn(List.of());

        assertDoesNotThrow(() -> clientService.updateHealthScore(1L, CURRENT_USER_ID));
        verify(clientMapper).updateHealthScore(1L, 80);
    }

    @Test
    void updateHealthScore_nullClient() {
        when(clientMapper.selectById(99L)).thenReturn(null);

        assertThrows(RuntimeException.class, () -> clientService.updateHealthScore(99L, CURRENT_USER_ID));
        verify(clientMapper, never()).updateHealthScore(anyLong(), anyInt());
    }

    @Test
    void searchByTags_emptyList() {
        List<Client> result = clientService.searchByTags(List.of(), CURRENT_USER_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void searchByTags_nullList() {
        List<Client> result = clientService.searchByTags(null, CURRENT_USER_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void searchByTags_filtersInaccessibleClients() {
        Client accessible = mockClient();
        Client inaccessible = mockClient();
        inaccessible.setId(2L);
        inaccessible.setUserId(99L);
        inaccessible.setCreatorId(99L);
        when(clientMapper.selectByTags(List.of("vip"))).thenReturn(List.of(accessible, inaccessible));

        List<Client> result = clientService.searchByTags(List.of("vip"), CURRENT_USER_ID);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void getClientDetail_notFound() {
        when(clientMapper.selectById(99L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(null);

        assertThrows(RuntimeException.class, () -> clientService.getClientDetail(99L, CURRENT_USER_ID));
    }

    @Test
    void getClientDetail_fallsBackToLegacyPersonStructure() {
        Person person = mockPerson(13L);
        when(clientMapper.selectById(13L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(person);

        ClientDetailVO result = clientService.getClientDetail(13L, CURRENT_USER_ID);

        assertNotNull(result);
        assertEquals("Legacy Person", result.getClient().getName());
        assertTrue(result.getProjects().isEmpty());
        assertEquals(0, result.getProjectStats().getTotal());
    }

    @Test
    void getClientInsights_notFound() {
        when(clientMapper.selectById(99L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(null);

        assertThrows(RuntimeException.class, () -> clientService.getClientInsights(99L, CURRENT_USER_ID));
    }

    @Test
    void getClientInsights_fallsBackToLegacyPersonStructure() {
        Person person = mockPerson(13L);
        when(clientMapper.selectById(13L)).thenReturn(null);
        when(personMapper.selectOne(any())).thenReturn(person);

        ClientInsightVO result = clientService.getClientInsights(13L, CURRENT_USER_ID);

        assertNotNull(result);
        assertEquals(13L, result.getClientId());
        assertEquals("Legacy Person", result.getClientName());
        assertTrue(result.getPreferences().isEmpty());
        assertFalse(result.getCommunicationTips().isEmpty());
    }
}
