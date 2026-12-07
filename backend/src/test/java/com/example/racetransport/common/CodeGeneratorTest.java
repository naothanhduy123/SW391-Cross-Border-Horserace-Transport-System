package com.example.racetransport.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.racetransport.common.entity.CodeSequence;
import com.example.racetransport.common.repository.CodeSequenceRepository;
import com.example.racetransport.common.service.CodeGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CodeGeneratorTest {

    private final CodeSequenceRepository repository = mock(CodeSequenceRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-31T17:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
    private final CodeGenerator generator = new CodeGenerator(repository, clock);

    @Test
    void firstCodeUsesBusinessYearAndStartsAtOne() {
        when(repository.findBySeqKey("REQ-2027")).thenReturn(Optional.empty());

        assertEquals("REQ-2027-0001", generator.next(CodeGenerator.REQUEST));

        ArgumentCaptor<CodeSequence> saved = ArgumentCaptor.forClass(CodeSequence.class);
        verify(repository).save(saved.capture());
        assertEquals("REQ-2027", saved.getValue().getSeqKey());
        assertEquals(2L, saved.getValue().getNextValue());
    }

    @Test
    void existingSequenceIsIncremented() {
        CodeSequence sequence = new CodeSequence();
        sequence.setSeqKey("TRIP-2027");
        sequence.setNextValue(123L);
        when(repository.findBySeqKey("TRIP-2027")).thenReturn(Optional.of(sequence));

        assertEquals("TRIP-2027-0123", generator.next(CodeGenerator.TRIP));

        assertEquals(124L, sequence.getNextValue());
        verify(repository).save(sequence);
    }

    @Test
    void seedingCanRaiseButNeverLowerTheCounter() {
        CodeSequence sequence = new CodeSequence();
        sequence.setSeqKey("REQ-2027");
        sequence.setNextValue(10L);
        when(repository.findBySeqKey("REQ-2027")).thenReturn(Optional.of(sequence));

        generator.ensureAtLeast(CodeGenerator.REQUEST, 2027, 20L);
        assertEquals(20L, sequence.getNextValue());
        generator.ensureAtLeast(CodeGenerator.REQUEST, 2027, 15L);
        assertEquals(20L, sequence.getNextValue());
    }
}
