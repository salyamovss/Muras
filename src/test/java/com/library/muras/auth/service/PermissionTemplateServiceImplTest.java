package com.library.muras.auth.service;

import com.library.muras.auth.dal.dto.request.PermissionTemplateRequest;
import com.library.muras.auth.dal.dto.response.PermissionTemplateResponse;
import com.library.muras.auth.dal.entity.PermissionTemplate;
import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.repository.PermissionTemplateRepository;
import com.library.muras.auth.service.impl.PermissionTemplateServiceImpl;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermissionTemplateServiceImplTest {

    @Mock PermissionTemplateRepository repository;
    @InjectMocks PermissionTemplateServiceImpl service;

    @Test
    void createsTemplate() {
        when(repository.findByNameIgnoreCase("Редактор справочников")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        PermissionTemplateResponse response = service.create(new PermissionTemplateRequest(
                "  Редактор справочников ", " ", Set.of(Permission.MATERIAL_EDIT, Permission.DICTIONARY_MANAGE)));

        assertThat(response.name()).isEqualTo("Редактор справочников");
        assertThat(response.description()).isNull();
        assertThat(response.permissions())
                .containsExactlyInAnyOrder(Permission.MATERIAL_EDIT, Permission.DICTIONARY_MANAGE);
    }

    @Test
    void nameMustBeUnique() {
        PermissionTemplate other = template("Администратор");
        when(repository.findByNameIgnoreCase("администратор")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.create(new PermissionTemplateRequest("администратор", null, Set.of())))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void templateKeepsItsOwnName() {
        PermissionTemplate existing = template("Администратор");
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repository.findByNameIgnoreCase("Администратор")).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        PermissionTemplateResponse response = service.update(existing.getId(),
                new PermissionTemplateRequest("Администратор", "Обычный набор", Set.of(Permission.MATERIAL_EDIT)));

        assertThat(response.description()).isEqualTo("Обычный набор");
        assertThat(response.permissions()).containsExactly(Permission.MATERIAL_EDIT);
    }

    @Test
    void unknownTemplateIsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(NotFoundException.class);
    }

    private static PermissionTemplate template(String name) {
        PermissionTemplate template = new PermissionTemplate();
        template.setId(UUID.randomUUID());
        template.setName(name);
        return template;
    }
}
