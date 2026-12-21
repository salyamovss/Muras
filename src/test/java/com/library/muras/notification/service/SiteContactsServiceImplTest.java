package com.library.muras.notification.service;

import com.library.muras.notification.dto.request.SiteContactsRequest;
import com.library.muras.notification.dto.response.SiteContactsResponse;
import com.library.muras.notification.entity.SiteSetting;
import com.library.muras.notification.repository.SiteSettingRepository;
import com.library.muras.notification.service.impl.SiteContactsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SiteContactsServiceImplTest {

    private final SiteSettingRepository repository = mock(SiteSettingRepository.class);
    private final Map<String, SiteSetting> stored = new HashMap<>();
    private final SiteContactsServiceImpl service = new SiteContactsServiceImpl(repository);

    @BeforeEach
    void setUp() {
        when(repository.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(stored.get(inv.<String>getArgument(0))));
        when(repository.save(any())).thenAnswer(inv -> {
            SiteSetting setting = inv.getArgument(0);
            stored.put(setting.getKey(), setting);
            return setting;
        });
    }

    @Test
    void emptyWhenNothingSaved() {
        SiteContactsResponse contacts = service.get();

        assertThat(contacts.email()).isNull();
        assertThat(contacts.phone()).isNull();
        assertThat(contacts.address().ru()).isNull();
    }

    @Test
    void savesTrimmedValuesAndSharesEmailWithSupport() {
        service.update(new SiteContactsRequest(" info@muras.kg ", " +996 555 000 000 ",
                new SiteContactsRequest.Address("Бишкек ш.", "г. Бишкек", "  ")));

        SiteContactsResponse contacts = service.get();
        assertThat(stored.get(SiteSetting.SUPPORT_EMAIL).getValue()).isEqualTo("info@muras.kg");
        assertThat(contacts.phone()).isEqualTo("+996 555 000 000");
        assertThat(contacts.address().ky()).isEqualTo("Бишкек ш.");
        assertThat(contacts.address().en()).isNull();
    }

    @Test
    void blankValueClearsField() {
        service.update(new SiteContactsRequest(null, "+996 555 000 000", null));
        service.update(new SiteContactsRequest(null, "", null));

        assertThat(service.get().phone()).isNull();
    }
}
