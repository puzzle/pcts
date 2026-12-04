package ch.puzzle.pctsmigration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.puzzle.pctsmigration.certificate.CertificateExtractionPipeline;
import ch.puzzle.pctsmigration.degree.DegreeExtractionPipeline;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.experience.ExperienceExtractionPipeline;
import ch.puzzle.pctsmigration.extractor.ExtractorService;
import ch.puzzle.pctsmigration.leadershipexperience.LeadershipExperienceExtractionPipeline;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.client.model.CertificateInputDto;
import org.openapitools.client.model.DegreeInputDto;
import org.openapitools.client.model.ExperienceInputDto;
import org.openapitools.client.model.LeadershipExperienceInputDto;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class MigrationControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ExtractorService extractorService;

    @Mock
    private CertificateExtractionPipeline certificatePipeline;

    @Mock
    private LeadershipExperienceExtractionPipeline leadershipExperiencePipeline;

    @Mock
    private DegreeExtractionPipeline degreeExtractionPipeline;

    @Mock
    private ExperienceExtractionPipeline experienceExtractionPipeline;

    @InjectMocks
    private MigrationController migrationController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(migrationController).build();
    }

    @Test
    void testCertificate_Success() throws Exception {
        MockMultipartFile mockFile = new MockMultipartFile("file",
                                                           "data.ods",
                                                           "application/vnd.oasis.opendocument.spreadsheet",
                                                           "dummy content".getBytes());

        CertificateInputDto dummyDto = new CertificateInputDto();
        when(extractorService.extract(any(), eq(certificatePipeline))).thenReturn(List.of(dummyDto));

        mockMvc
                .perform(multipart("/api/migration/certificate").file(mockFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));

        verify(extractorService, times(1)).extract(any(), eq(certificatePipeline));
        verify(certificatePipeline, times(1)).create(anyList());
    }

    @Test
    void testCertificates_AllFilesSuccessful() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("files", "file1.ods", "text/plain", "content1".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files", "file2.ods", "text/plain", "content2".getBytes());

        CertificateInputDto dummyDto1 = new CertificateInputDto();
        CertificateInputDto dummyDto2 = new CertificateInputDto();

        when(extractorService.extract(any(), eq(certificatePipeline)))
                .thenReturn(List.of(dummyDto1))
                .thenReturn(List.of(dummyDto2));

        mockMvc
                .perform(multipart("/api/migration/certificates").file(file1).file(file2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles").isMap())
                .andExpect(jsonPath("$.successfulFiles.length()").value(2))
                .andExpect(jsonPath("$.failedFiles").isArray())
                .andExpect(jsonPath("$.failedFiles.length()").value(0));

        verify(extractorService, times(2)).extract(any(), eq(certificatePipeline));
        verify(certificatePipeline, times(2)).create(anyList());
    }

    @Test
    void testCertificates_PartialFailureAndSuccess() throws Exception {
        MockMultipartFile successFile = new MockMultipartFile("files", "success.ods", "text/plain", "good".getBytes());
        MockMultipartFile errorFile = new MockMultipartFile("files", "error.ods", "text/plain", "bad".getBytes());

        CertificateInputDto dummyDto = new CertificateInputDto();

        MigrationException mockException = mock(MigrationException.class);
        when(mockException.getMessage()).thenReturn("Parsing failed miserably");

        when(extractorService.extract(any(), eq(certificatePipeline)))
                .thenReturn(List.of(dummyDto))
                .thenThrow(mockException);

        mockMvc
                .perform(multipart("/api/migration/certificates").file(successFile).file(errorFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles[0].filename").value("error.ods"));
        verify(certificatePipeline, times(1)).create(anyList());
    }

    @Test
    void testLeadershipExperience_Success() throws Exception {
        MockMultipartFile mockFile = new MockMultipartFile("file",
                                                           "leadership_data.ods",
                                                           "application/vnd.oasis.opendocument.spreadsheet",
                                                           "dummy content".getBytes());

        LeadershipExperienceInputDto dummyDto = new LeadershipExperienceInputDto();
        when(extractorService.extract(any(), eq(leadershipExperiencePipeline))).thenReturn(List.of(dummyDto));

        mockMvc
                .perform(multipart("/api/migration/leadershipexperience").file(mockFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));

        verify(extractorService, times(1)).extract(any(), eq(leadershipExperiencePipeline));
        verify(leadershipExperiencePipeline, times(1)).create(anyList());
    }

    @Test
    void testLeadershipExperiences_AllFilesSuccessful() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("files",
                                                        "leadership1.ods",
                                                        "text/plain",
                                                        "content1".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files",
                                                        "leadership2.ods",
                                                        "text/plain",
                                                        "content2".getBytes());

        LeadershipExperienceInputDto dummyDto1 = new LeadershipExperienceInputDto();
        LeadershipExperienceInputDto dummyDto2 = new LeadershipExperienceInputDto();

        when(extractorService.extract(any(), eq(leadershipExperiencePipeline)))
                .thenReturn(List.of(dummyDto1))
                .thenReturn(List.of(dummyDto2));

        mockMvc
                .perform(multipart("/api/migration/leadershipexperiences").file(file1).file(file2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles").isMap())
                .andExpect(jsonPath("$.successfulFiles.length()").value(2))
                .andExpect(jsonPath("$.failedFiles").isArray())
                .andExpect(jsonPath("$.failedFiles.length()").value(0));

        verify(extractorService, times(2)).extract(any(), eq(leadershipExperiencePipeline));
        verify(leadershipExperiencePipeline, times(2)).create(anyList());
    }

    @Test
    void testLeadershipExperiences_PartialFailureAndSuccess() throws Exception {
        MockMultipartFile successFile = new MockMultipartFile("files",
                                                              "leadership_success.ods",
                                                              "text/plain",
                                                              "good".getBytes());
        MockMultipartFile errorFile = new MockMultipartFile("files",
                                                            "leadership_error.ods",
                                                            "text/plain",
                                                            "bad".getBytes());

        LeadershipExperienceInputDto dummyDto = new LeadershipExperienceInputDto();

        MigrationException mockException = mock(MigrationException.class);
        when(mockException.getMessage()).thenReturn("Parsing failed miserably for leadership");

        when(extractorService.extract(any(), eq(leadershipExperiencePipeline)))
                .thenReturn(List.of(dummyDto))
                .thenThrow(mockException);

        mockMvc
                .perform(multipart("/api/migration/leadershipexperiences").file(successFile).file(errorFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles[0].filename").value("leadership_error.ods"));
        verify(leadershipExperiencePipeline, times(1)).create(anyList());
    }

    @Test
    void testDegree_Success() throws Exception {
        MockMultipartFile mockFile = new MockMultipartFile("file",
                                                           "degree_data.ods",
                                                           "application/vnd.oasis.opendocument.spreadsheet",
                                                           "dummy content".getBytes());

        DegreeInputDto dummyDto = new DegreeInputDto();
        when(extractorService.extract(any(), eq(degreeExtractionPipeline))).thenReturn(List.of(dummyDto));

        mockMvc
                .perform(multipart("/api/migration/degree").file(mockFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));

        verify(extractorService, times(1)).extract(any(), eq(degreeExtractionPipeline));
        verify(degreeExtractionPipeline, times(1)).create(anyList());
    }

    @Test
    void testDegrees_AllFilesSuccessful() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("files", "degree1.ods", "text/plain", "content1".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files", "degree2.ods", "text/plain", "content2".getBytes());

        DegreeInputDto dummyDto1 = new DegreeInputDto();
        DegreeInputDto dummyDto2 = new DegreeInputDto();

        when(extractorService.extract(any(), eq(degreeExtractionPipeline)))
                .thenReturn(List.of(dummyDto1))
                .thenReturn(List.of(dummyDto2));

        mockMvc
                .perform(multipart("/api/migration/degrees").file(file1).file(file2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles").isMap())
                .andExpect(jsonPath("$.successfulFiles.length()").value(2))
                .andExpect(jsonPath("$.failedFiles").isArray())
                .andExpect(jsonPath("$.failedFiles.length()").value(0));

        verify(extractorService, times(2)).extract(any(), eq(degreeExtractionPipeline));
        verify(degreeExtractionPipeline, times(2)).create(anyList());
    }

    @Test
    void testDegrees_PartialFailureAndSuccess() throws Exception {
        MockMultipartFile successFile = new MockMultipartFile("files",
                                                              "degree_success.ods",
                                                              "text/plain",
                                                              "good".getBytes());
        MockMultipartFile errorFile = new MockMultipartFile("files",
                                                            "degree_error.ods",
                                                            "text/plain",
                                                            "bad".getBytes());

        DegreeInputDto dummyDto = new DegreeInputDto();

        MigrationException mockException = mock(MigrationException.class);
        when(mockException.getMessage()).thenReturn("Parsing failed miserably for degree");

        when(extractorService.extract(any(), eq(degreeExtractionPipeline)))
                .thenReturn(List.of(dummyDto))
                .thenThrow(mockException);

        mockMvc
                .perform(multipart("/api/migration/degrees").file(successFile).file(errorFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles[0].filename").value("degree_error.ods"));
        verify(degreeExtractionPipeline, times(1)).create(anyList());
    }

    @Test
    void testExperience_Success() throws Exception {
        MockMultipartFile mockFile = new MockMultipartFile("file",
                                                           "experience_data.ods",
                                                           "application/vnd.oasis.opendocument.spreadsheet",
                                                           "dummy content".getBytes());

        ExperienceInputDto dummyDto = new ExperienceInputDto();
        when(extractorService.extract(any(), eq(experienceExtractionPipeline))).thenReturn(List.of(dummyDto));

        mockMvc
                .perform(multipart("/api/migration/experience").file(mockFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));

        verify(extractorService, times(1)).extract(any(), eq(experienceExtractionPipeline));
        verify(experienceExtractionPipeline, times(1)).create(anyList());
    }

    @Test
    void testExperiences_AllFilesSuccessful() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("files",
                                                        "experience1.ods",
                                                        "text/plain",
                                                        "content1".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files",
                                                        "experience2.ods",
                                                        "text/plain",
                                                        "content2".getBytes());

        ExperienceInputDto dummyDto1 = new ExperienceInputDto();
        ExperienceInputDto dummyDto2 = new ExperienceInputDto();

        when(extractorService.extract(any(), eq(experienceExtractionPipeline)))
                .thenReturn(List.of(dummyDto1))
                .thenReturn(List.of(dummyDto2));

        mockMvc
                .perform(multipart("/api/migration/experiences").file(file1).file(file2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles").isMap())
                .andExpect(jsonPath("$.successfulFiles.length()").value(2))
                .andExpect(jsonPath("$.failedFiles").isArray())
                .andExpect(jsonPath("$.failedFiles.length()").value(0));

        verify(extractorService, times(2)).extract(any(), eq(experienceExtractionPipeline));
        verify(experienceExtractionPipeline, times(2)).create(anyList());
    }

    @Test
    void testExperiences_PartialFailureAndSuccess() throws Exception {
        MockMultipartFile successFile = new MockMultipartFile("files",
                                                              "experience_success.ods",
                                                              "text/plain",
                                                              "good".getBytes());
        MockMultipartFile errorFile = new MockMultipartFile("files",
                                                            "experience_error.ods",
                                                            "text/plain",
                                                            "bad".getBytes());

        ExperienceInputDto dummyDto = new ExperienceInputDto();

        MigrationException mockException = mock(MigrationException.class);
        when(mockException.getMessage()).thenReturn("Parsing failed miserably for experience");

        when(extractorService.extract(any(), eq(experienceExtractionPipeline)))
                .thenReturn(List.of(dummyDto))
                .thenThrow(mockException);

        mockMvc
                .perform(multipart("/api/migration/experiences").file(successFile).file(errorFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.successfulFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles.length()").value(1))
                .andExpect(jsonPath("$.failedFiles[0].filename").value("experience_error.ods"));
        verify(experienceExtractionPipeline, times(1)).create(anyList());
    }

    @ParameterizedTest
    @ValueSource(strings = { "/api/migration/leadershipexperience", "/api/migration/certificate",
            "/api/migration/degree", "/api/migration/experience" })
    void testEndpoint_MissingFileReturns400(String url) throws Exception {
        mockMvc.perform(multipart(url)).andExpect(status().isBadRequest());
    }
}