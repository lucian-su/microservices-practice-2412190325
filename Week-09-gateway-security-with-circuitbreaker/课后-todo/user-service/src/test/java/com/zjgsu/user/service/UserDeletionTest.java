package com.zjgsu.user.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.zjgsu.user.controller.DeleteDemoController;
import com.zjgsu.user.exception.ResourceNotFoundException;
import com.zjgsu.user.exception.SimulatedFailureException;
import com.zjgsu.user.model.User;
import com.zjgsu.user.repository.UserRepository;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@SpringBootTest
class UserDeletionTest {

  @Autowired UserService users;
  @Autowired UserRepository repository;
  @Autowired RestTemplate restTemplate;
  @Autowired ApplicationContext context;
  @MockitoBean DiscoveryClient discovery;
  MockRestServiceServer remote;
  User user;

  @BeforeEach
  void prepare() {
    repository.deleteAll();
    user = users.create("alice", "alice@example.com");
    remote = MockRestServiceServer.bindTo(restTemplate).build();
    when(discovery.getInstances("todo-service")).thenReturn(List.of(
        new DefaultServiceInstance("t1", "todo-service", "todo-service", 8082, false)));
  }

  @Test
  void refusesDeletionWhenTodosExist() {
    remote.expect(requestTo(todosUrl())).andRespond(withSuccess("[{\"id\":\"T1\"}]",
        MediaType.APPLICATION_JSON));
    assertThrows(IllegalStateException.class, () -> users.deleteRestricted(user.getId()));
    assertTrue(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void deletesWhenTheCheckReturnsNoTodos() {
    remote.expect(requestTo(todosUrl())).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
    users.deleteRestricted(user.getId());
    assertFalse(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void aTodoCreatedAfterTheCheckCanSurviveDeletion() {
    List<String> remoteTodos = new ArrayList<>();
    remote.expect(requestTo(todosUrl())).andRespond(request -> {
      // The response is an empty snapshot, but another request now creates a Todo.
      remoteTodos.add("T1");
      return withSuccess("[]", MediaType.APPLICATION_JSON).createResponse(request);
    });
    users.deleteRestricted(user.getId());
    assertFalse(repository.existsById(user.getId()));
    assertEquals(List.of("T1"), remoteTodos);
    remote.verify();
  }

  @Test
  void softDeletionPreservesHistoryButExcludesNormalQueries() {
    users.softDelete(user.getId());
    assertTrue(users.findRecord(user.getId()).isDeleted());
    assertThrows(ResourceNotFoundException.class, () -> users.findById(user.getId()));
    assertTrue(users.findAll().isEmpty());
    assertThrows(IllegalStateException.class, () -> users.create("alice", "new@example.com"));
  }

  @Test
  void unsafeDeletionDoesNotContactTodoService() {
    users.deleteUnsafe(user.getId());
    assertFalse(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void cascadeDeletesTheUserAfterRemoteCleanup() {
    remote.expect(requestTo(todosUrl())).andExpect(method(HttpMethod.DELETE))
        .andRespond(withNoContent());
    users.deleteCascade(user.getId(), false);
    assertFalse(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void localRollbackCannotRestoreRemoteTodos() {
    List<String> remoteTodos = new ArrayList<>(List.of("T1"));
    remote.expect(requestTo(todosUrl())).andExpect(method(HttpMethod.DELETE))
        .andRespond(request -> {
          remoteTodos.clear();
          return withNoContent().createResponse(request);
        });
    assertThrows(SimulatedFailureException.class,
        () -> users.deleteCascade(user.getId(), true));
    assertTrue(repository.existsById(user.getId()));
    assertTrue(remoteTodos.isEmpty());
    remote.verify();
  }

  @Test
  void aTimeoutCanOccurAfterRemoteDeletionCompleted() {
    List<String> remoteTodos = new ArrayList<>(List.of("T1"));
    remote.expect(requestTo(todosUrl())).andExpect(method(HttpMethod.DELETE))
        .andRespond(request -> {
          remoteTodos.clear();
          throw new SocketTimeoutException("Response lost after remote commit");
        });
    assertThrows(ResourceAccessException.class,
        () -> users.deleteCascade(user.getId(), false));
    assertTrue(repository.existsById(user.getId()));
    assertTrue(remoteTodos.isEmpty());
    remote.verify();
  }

  @Test
  void unavailableDependencyDoesNotAllowRestrictedDeletion() {
    remote.expect(requestTo(todosUrl())).andRespond(withServerError());
    assertThrows(HttpServerErrorException.class, () -> users.deleteRestricted(user.getId()));
    assertTrue(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void destructiveDemoRoutesAreDisabledByDefault() {
    assertTrue(context.getBeansOfType(DeleteDemoController.class).isEmpty());
  }

  @Test
  void missingInstancesPreventRestrictedAndCascadeDeletion() {
    when(discovery.getInstances("todo-service")).thenReturn(List.of());
    assertThrows(ResourceAccessException.class, () -> users.deleteRestricted(user.getId()));
    assertThrows(ResourceAccessException.class, () -> users.deleteCascade(user.getId(), false));
    assertTrue(repository.existsById(user.getId()));
    remote.verify();
  }

  @Test
  void reverseDeletionAlsoUsesTheCurrentDiscoveredAddress() {
    when(discovery.getInstances("todo-service")).thenReturn(List.of(
        new DefaultServiceInstance("t2", "todo-service", "todo-service", 9082, false)));
    remote.expect(requestTo("http://todo-service:9082/api/todos/user/" + user.getId()))
        .andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());
    users.deleteCascade(user.getId(), false);
    assertFalse(repository.existsById(user.getId()));
    remote.verify();
  }

  private String todosUrl() {
    return "http://todo-service:8082/api/todos/user/" + user.getId();
  }
}
