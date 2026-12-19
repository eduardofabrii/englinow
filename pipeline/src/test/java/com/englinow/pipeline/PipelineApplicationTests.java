package com.englinow.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "englinow.run=false")
class PipelineApplicationTests {

    @Autowired
    CollectProperties props;

    @Test
    void loadsTheFeedsAndSourcesFromApplicationYaml() {
        assertThat(props.feeds()).hasSize(9);
        assertThat(props.feeds()).filteredOn(CollectProperties.Feed::googleNews).hasSize(2);
        assertThat(props.sources()).anySatisfy(s -> {
            assertThat(s.name()).isEqualTo("Folha");
            assertThat(s.aliases()).containsExactly("folha de s.paulo");
        });
    }
}
