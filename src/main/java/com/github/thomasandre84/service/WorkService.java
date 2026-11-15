package com.github.thomasandre84.service;

import com.github.thomasandre84.domain.User;
import com.github.thomasandre84.domain.Work;
import com.github.thomasandre84.domain.WorkStatus;
import com.github.thomasandre84.domain.WorkTime;
import com.github.thomasandre84.dto.UpdateWorkDto;
import com.github.thomasandre84.dto.UpdateWorkTimeDto;
import com.github.thomasandre84.dto.WorkDto;
import com.github.thomasandre84.dto.WorkTimeDto;
import com.github.thomasandre84.repository.WorkRepository;
import com.github.thomasandre84.repository.WorkTimeRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import java.util.List;
import java.util.UUID;

/**
 * Alle Operationen beziehen sich ausschließlich auf Daten des angemeldeten Benutzers.
 * Fremde oder unbekannte IDs werden gleich behandelt (404), damit nicht erkennbar ist,
 * ob ein Datensatz eines anderen Benutzers existiert.
 */
@ApplicationScoped
public class WorkService {
    private final WorkRepository workRepository;
    private final WorkTimeRepository workTimeRepository;
    private final CurrentUserService currentUserService;

    @Inject
    public WorkService(WorkRepository workRepository,
                       WorkTimeRepository workTimeRepository,
                       CurrentUserService currentUserService) {
        this.workRepository = workRepository;
        this.workTimeRepository = workTimeRepository;
        this.currentUserService = currentUserService;
    }

    public List<WorkDto> getWorks() {
        return workRepository.listByOwner(currentUser()).stream()
                .map(WorkService::mapWork)
                .toList();
    }

    public WorkDto getWorkById(UUID id) {
        return mapWork(findOwnWork(id));
    }

    @Transactional
    public WorkDto createWork(UpdateWorkDto updateWorkDto) {
        Work work = new Work();
        work.setName(updateWorkDto.name());
        if (updateWorkDto.status() != null) {
            work.setStatus(updateWorkDto.status());
        } else {
            work.setStatus(WorkStatus.IN_PROGRESS);
        }
        work.setOwner(currentUser());
        workRepository.persist(work);
        return mapWork(work);
    }

    @Transactional
    public void deleteWork(UUID id) {
        workRepository.delete(findOwnWork(id));
    }

    @Transactional
    public WorkDto updateWork(UUID id, UpdateWorkDto updateWorkDto) {
        Work work = findOwnWork(id);
        work.setName(updateWorkDto.name());
        work.setStatus(updateWorkDto.status());
        return mapWork(work);
    }

    public List<WorkTimeDto> getWorkTimes(UUID workId) {
        Work work = findOwnWork(workId);
        return workTimeRepository.findByWork(work).stream()
                .map(WorkService::mapWorkTime)
                .toList();
    }

    @Transactional
    public WorkTimeDto createWorkTime(UpdateWorkTimeDto updateWorkTimeDto) {
        if (updateWorkTimeDto.workId() == null) {
            throw new NotFoundException("Work not found");
        }
        Work work = findOwnWork(updateWorkTimeDto.workId());
        WorkTime workTime = new WorkTime();
        workTime.setWork(work);
        workTimeRepository.persist(workTime);
        return new WorkTimeDto(workTime.getId(), workTime.getStartTime(), null, null);
    }

    @Transactional
    public WorkTimeDto updateWorkTime(UUID id, UpdateWorkTimeDto updateWorkTimeDto) {
        WorkTime workTime = findOwnWorkTime(id);
        workTime.setStartTime(updateWorkTimeDto.startTime());
        workTime.setEndTime(updateWorkTimeDto.endTime());
        workTimeRepository.persist(workTime);
        return mapWorkTime(workTime);
    }

    @Transactional
    public void deleteWorkTime(UUID id) {
        workTimeRepository.delete(findOwnWorkTime(id));
    }

    public Long getWorkTimeSummary(UUID workId) {
        Work work = findOwnWork(workId);
        return workTimeRepository.findByWork(work).stream()
                .map(WorkService::calcWorkingMinutes)
                .reduce(Long::sum)
                .orElse(null);
    }

    private User currentUser() {
        return currentUserService.getCurrentUser();
    }

    private Work findOwnWork(UUID id) {
        return workRepository.findByIdAndOwner(id, currentUser())
                .orElseThrow(() -> new NotFoundException("Work not found"));
    }

    private WorkTime findOwnWorkTime(UUID id) {
        return workTimeRepository.findByIdAndOwner(id, currentUser())
                .orElseThrow(() -> new NotFoundException("WorkTime not found"));
    }

    private static WorkDto mapWork(Work work) {
        return new WorkDto(work.getId(), work.getName(), work.getStatus());
    }

    private static WorkTimeDto mapWorkTime(WorkTime workTime) {
        return new WorkTimeDto(workTime.getId(), workTime.getStartTime(), workTime.getEndTime(), calcWorkingMinutes(workTime));
    }

    private static Long calcWorkingMinutes(WorkTime workTime) {
        return workTime.getWorkTime() / 60L;
    }
}
