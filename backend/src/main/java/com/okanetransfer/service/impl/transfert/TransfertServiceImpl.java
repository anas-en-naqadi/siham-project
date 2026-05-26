package com.okanetransfer.service.impl.transfert;


import com.okanetransfer.entity.agence.Agence;
import com.okanetransfer.entity.devise.Corridor;
import com.okanetransfer.entity.devise.GrilleTarifaire;
import com.okanetransfer.entity.transfert.Beneficiaire;
import com.okanetransfer.entity.transfert.Expediteur;
import com.okanetransfer.entity.transfert.Transfert;
import com.okanetransfer.entity.user.Agent;
import com.okanetransfer.entity.user.Client;
import com.okanetransfer.entity.user.PieceIdentite;
import com.okanetransfer.repository.agence.AgenceRepository;
import com.okanetransfer.repository.devise.CorridorRepository;
import com.okanetransfer.repository.devise.GrilleTarifaireRepository;
import com.okanetransfer.repository.transfert.BeneficiaireRepository;
import com.okanetransfer.repository.transfert.ExpediteurRepository;
import com.okanetransfer.repository.transfert.TransfertRepository;
import com.okanetransfer.repository.user.PieceIdentiteRepository;
import com.okanetransfer.repository.user.UtilisateurRepository;
import com.okanetransfer.service.converter.transfert.TransfertConverter;
import com.okanetransfer.service.dto.transfert.request.CreateTransfertRequest;
import com.okanetransfer.service.dto.transfert.request.CreateTransfertAvecNouveauClientRequest;
import com.okanetransfer.service.dto.transfert.request.PaiementRequest;
import com.okanetransfer.service.dto.transfert.request.UpdateTransfertRequest;
import com.okanetransfer.service.dto.transfert.response.TransfertResponse;
import com.okanetransfer.service.dto.user.request.PieceIdentiteRequest;
import com.okanetransfer.service.dto.user.response.PieceIdentiteResponse;
import com.okanetransfer.service.facade.transfert.ITransfertService;
import com.okanetransfer.service.facade.user.PieceIdentiteService;
import com.okanetransfer.shared.enums.RoleUtilisateur;
import com.okanetransfer.shared.enums.StatutTransfert;
import com.okanetransfer.shared.exception.TransfertNotFoundException;
import com.okanetransfer.shared.util.CodeGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class TransfertServiceImpl implements ITransfertService {

    private final TransfertRepository transfertRepository;
    private final BeneficiaireRepository beneficiaireRepository;
    private final ExpediteurRepository expediteurRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PieceIdentiteRepository pieceIdentiteRepository;
    private final AgenceRepository agenceRepository;
    private final CorridorRepository corridorRepository;
    private final GrilleTarifaireRepository grilleTarifaireRepository;
    private final PieceIdentiteService pieceIdentiteService;
    private final CodeGenerator codeGenerator;
    private final PasswordEncoder passwordEncoder;

    public TransfertServiceImpl(
            TransfertRepository transfertRepository,
            BeneficiaireRepository beneficiaireRepository,
            ExpediteurRepository expediteurRepository,
            UtilisateurRepository utilisateurRepository,
            PieceIdentiteRepository pieceIdentiteRepository,
            AgenceRepository agenceRepository,
            CorridorRepository corridorRepository,
            GrilleTarifaireRepository grilleTarifaireRepository,
            PieceIdentiteService pieceIdentiteService,
            CodeGenerator codeGenerator,
            PasswordEncoder passwordEncoder) {

        this.transfertRepository = transfertRepository;
        this.beneficiaireRepository = beneficiaireRepository;
        this.expediteurRepository = expediteurRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.pieceIdentiteRepository = pieceIdentiteRepository;
        this.agenceRepository = agenceRepository;
        this.corridorRepository = corridorRepository;
        this.grilleTarifaireRepository = grilleTarifaireRepository;
        this.pieceIdentiteService = pieceIdentiteService;
        this.codeGenerator = codeGenerator;
        this.passwordEncoder = passwordEncoder;
    }

    // ── Lecture ───────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<TransfertResponse> getAllTransferts() {
        return transfertRepository.findAll()
                .stream()
                .map(TransfertConverter::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TransfertResponse getTransfertById(Long id) {
        Transfert transfert = transfertRepository.findById(id)
                .orElseThrow(() -> new TransfertNotFoundException("Transfert introuvable"));
        return TransfertConverter.toResponse(transfert);
    }

    @Override
    @Transactional(readOnly = true)
    public TransfertResponse getByCodeRetrait(String codeRetrait) {
        String codeNormalise = codeGenerator.normaliseCodeRetrait(codeRetrait);
        Transfert transfert = transfertRepository
            .findByCodeRetraitNormalise(codeNormalise)
                .orElseThrow(() -> new TransfertNotFoundException("Transfert introuvable"));
        return TransfertConverter.toResponse(transfert);
    }

    @Override
    @Transactional(readOnly = true)
    public TransfertResponse getByTelephoneBeneficiaire(String telephone) {
        List<Transfert> resultats = transfertRepository
                .findByBeneficiairePhone(telephone);

        if (resultats.isEmpty()) {
            throw new TransfertNotFoundException("Aucun transfert trouvé pour ce numéro");
        }

        // Le premier = le plus récent (ORDER BY creeLe DESC)
        return TransfertConverter.toResponse(resultats.get(0));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransfertResponse> getMesTransferts(Long clientId) {
        return transfertRepository.findByExpediteurClientId(clientId)
                .stream()
                .map(TransfertConverter::toResponse)
                .toList();
    }

    // ── Écriture ──────────────────────────────────────────────────────────────

    @Override
    public TransfertResponse creerTransfert(CreateTransfertRequest request) {

        if (request.getMontant() == null || request.getMontant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Montant invalide");
        }

        // Récupération des entités liées
        Client client = request.getClientId() == null
                ? null
                : utilisateurRepository.findClientById(request.getClientId()).orElse(null);

        PieceIdentite pieceIdentite = null;
        if (request.getPieceIdentiteId() != null) {
            pieceIdentite = client == null
                    ? pieceIdentiteRepository.findById(request.getPieceIdentiteId()).orElse(null)
                    : pieceIdentiteRepository.findByIdAndClientId(request.getPieceIdentiteId(), client.getId()).orElse(null);
        }

        Agent agent = request.getAgentId() == null
                ? null
                : utilisateurRepository.findAgentById(request.getAgentId()).orElse(null);

        Agence agenceEnvoi = request.getAgenceEnvoiId() == null
                ? (agent != null ? agent.getAgence() : null)
                : agenceRepository.findById(request.getAgenceEnvoiId()).orElse(null);

        Corridor corridor = request.getCorridorId() == null
                ? null
                : corridorRepository.findById(request.getCorridorId()).orElse(null);

        GrilleTarifaire grilleTarifaire = request.getGrilleTarifaireId() == null
                ? null
                : grilleTarifaireRepository.findById(request.getGrilleTarifaireId()).orElse(null);

        // Expéditeur
        Expediteur expediteur = new Expediteur();
        expediteur.setClient(client);
        expediteur.setPieceConfirmee(pieceIdentite);
        expediteur = expediteurRepository.save(expediteur);

        // Bénéficiaire
        Beneficiaire beneficiaire = new Beneficiaire();
        beneficiaire.setNom(request.getNomBeneficiaire());
        beneficiaire.setPrenom(request.getPrenomBeneficiaire());
        beneficiaire.setTelephone(request.getTelephoneBeneficiaire());
        beneficiaire.setPays(request.getPaysBeneficiaire());
        beneficiaire.setSurListeSurveillance(false);
        beneficiaire = beneficiaireRepository.save(beneficiaire);

        // Calcul des frais
        BigDecimal frais;
        if (grilleTarifaire != null) {
            BigDecimal fraisVariables = request.getMontant()
                    .multiply(grilleTarifaire.getFraisPourcentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            frais = grilleTarifaire.getFraisFixe().add(fraisVariables);
        } else {
            // fallback 5% en attendant l'intégration complète
            frais = request.getMontant().multiply(BigDecimal.valueOf(0.05));
        }

        BigDecimal commissionAgence = grilleTarifaire != null && grilleTarifaire.getPartAgence() != null
            ? grilleTarifaire.getPartAgence()
            : BigDecimal.ZERO;

        // Calcul montant reçu — converti en devise destination si corridor disponible
        BigDecimal montantNetMAD = request.getMontant().subtract(frais).subtract(commissionAgence);
        BigDecimal montantRecu;

        if (corridor != null
                && corridor.getDeviseSource() != null
                && corridor.getDeviseDestination() != null
                && corridor.getDeviseDestination().getTauxVersEuro().compareTo(BigDecimal.ZERO) != 0) {

            BigDecimal taux = corridor.getDeviseSource().getTauxVersEuro()
                    .divide(corridor.getDeviseDestination().getTauxVersEuro(), 4, RoundingMode.HALF_UP);
            montantRecu = montantNetMAD.multiply(taux).setScale(2, RoundingMode.HALF_UP);
        } else {
            montantRecu = montantNetMAD;
        }

        // Génération des identifiants
        String codeRetrait = codeGenerator.generateCodeRetrait();
        String numeroReference = "TRF-" + System.currentTimeMillis();

        // Construction du transfert
        Transfert transfert = new Transfert();
        transfert.setCodeRetrait(codeRetrait);
        transfert.setNumeroReference(numeroReference);
        transfert.setMontantEnvoye(request.getMontant());
        transfert.setMontantRecu(montantRecu);
        transfert.setFrais(frais);
        transfert.setStatut(StatutTransfert.EN_ATTENTE);
        transfert.setBeneficiaire(beneficiaire);
        transfert.setExpediteur(expediteur);
        transfert.setAgentSaisie(agent);
        transfert.setAgenceEnvoi(agenceEnvoi);
        transfert.setCorridor(corridor);
        transfert.setGrilleTarifaire(grilleTarifaire);

        transfert = transfertRepository.save(transfert);
        return TransfertConverter.toResponse(transfert);
    }

    @Override
    public TransfertResponse creerTransfertAvecNouveauClient(CreateTransfertAvecNouveauClientRequest request) {
        validerTransfertAvecNouveauClient(request);

        CreateTransfertAvecNouveauClientRequest.NouveauClientRequest nouveauClientRequest =
                request.getNouveauClient();

        String telephoneClient = normaliserTelephone(nouveauClientRequest.getTelephone());
        String emailClient = nouveauClientRequest.getEmail().trim();
        if (utilisateurRepository.findClientByTelephone(telephoneClient).isPresent()) {
            throw new IllegalArgumentException("Un client actif existe déjà avec ce téléphone.");
        }
        if (utilisateurRepository.existsByEmail(emailClient)) {
            throw new IllegalArgumentException("Un client actif existe déjà avec cet email.");
        }

        Client client = new Client();
        client.setNom(nouveauClientRequest.getNom().trim());
        client.setPrenom(nouveauClientRequest.getPrenom().trim());
        client.setTelephone(telephoneClient);
        client.setEmail(emailClient);
        client.setMotDePasseHash(passwordEncoder.encode(nouveauClientRequest.getMotDePasse()));
        client.setPays(nouveauClientRequest.getPays().trim());
        client.setRole(RoleUtilisateur.ROLE_CLIENT);
        client.setActif(true);
        client.setTwoFactorActive(false);
        client = utilisateurRepository.save(client);

        PieceIdentiteRequest pieceRequest = request.getPieceIdentite();
        pieceRequest.setNumero(pieceRequest.getNumero().trim());
        pieceRequest.setType(pieceRequest.getType().trim());
        pieceRequest.setPaysEmetteur(pieceRequest.getPaysEmetteur().trim());
        PieceIdentiteResponse piece = pieceIdentiteService.ajouterPiece(client.getId(), pieceRequest);

        CreateTransfertRequest transfertRequest = new CreateTransfertRequest();
        transfertRequest.setClientId(client.getId());
        transfertRequest.setPieceIdentiteId(piece.getId());
        transfertRequest.setAgentId(request.getAgentId());
        transfertRequest.setAgenceEnvoiId(request.getAgenceEnvoiId());
        transfertRequest.setCorridorId(request.getCorridorId());
        transfertRequest.setGrilleTarifaireId(request.getGrilleTarifaireId());
        transfertRequest.setNomBeneficiaire(request.getNomBeneficiaire().trim());
        transfertRequest.setPrenomBeneficiaire(request.getPrenomBeneficiaire().trim());
        transfertRequest.setTelephoneBeneficiaire(normaliserTelephone(request.getTelephoneBeneficiaire()));
        transfertRequest.setPaysBeneficiaire(request.getPaysBeneficiaire().trim());
        transfertRequest.setMontant(request.getMontant());

        return creerTransfert(transfertRequest);
    }

    private void validerTransfertAvecNouveauClient(CreateTransfertAvecNouveauClientRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La demande de transfert est obligatoire.");
        }
        if (request.getMontant() == null || request.getMontant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant invalide.");
        }
        if (request.getNouveauClient() == null) {
            throw new IllegalArgumentException("Les informations du nouveau client sont obligatoires.");
        }
        if (isBlank(request.getNouveauClient().getNom())) {
            throw new IllegalArgumentException("Le nom du client est obligatoire.");
        }
        if (isBlank(request.getNouveauClient().getPrenom())) {
            throw new IllegalArgumentException("Le prénom du client est obligatoire.");
        }
        if (isBlank(request.getNouveauClient().getEmail())) {
            throw new IllegalArgumentException("L'email du client est obligatoire.");
        }
        if (isBlank(request.getNouveauClient().getMotDePasse())) {
            throw new IllegalArgumentException("Le mot de passe du client est obligatoire.");
        }
        if (isBlank(request.getNouveauClient().getPays())) {
            throw new IllegalArgumentException("Le pays du client est obligatoire.");
        }
        validerTelephone(request.getNouveauClient().getTelephone(), "Format téléphone client invalide.");
        validerEmail(request.getNouveauClient().getEmail());
        validerMotDePasse(request.getNouveauClient().getMotDePasse());

        if (request.getPieceIdentite() == null) {
            throw new IllegalArgumentException("La pièce d'identité est obligatoire.");
        }
        if (isBlank(request.getPieceIdentite().getNumero())) {
            throw new IllegalArgumentException("Le numéro de pièce est obligatoire.");
        }
        if (isBlank(request.getPieceIdentite().getType())) {
            throw new IllegalArgumentException("Le type de pièce est obligatoire.");
        }
        if (!request.getPieceIdentite().getType().trim().matches("^(CIN|PASSEPORT|CARTE_SEJOUR|PERMIS)$")) {
            throw new IllegalArgumentException("Type de pièce invalide.");
        }
        if (isBlank(request.getPieceIdentite().getPaysEmetteur())) {
            throw new IllegalArgumentException("Le pays émetteur est obligatoire.");
        }

        if (isBlank(request.getNomBeneficiaire())) {
            throw new IllegalArgumentException("Le nom du bénéficiaire est obligatoire.");
        }
        if (isBlank(request.getPrenomBeneficiaire())) {
            throw new IllegalArgumentException("Le prénom du bénéficiaire est obligatoire.");
        }
        if (isBlank(request.getPaysBeneficiaire())) {
            throw new IllegalArgumentException("Le pays du bénéficiaire est obligatoire.");
        }
        validerTelephone(request.getTelephoneBeneficiaire(), "Format téléphone bénéficiaire invalide.");
    }

    private void validerTelephone(String telephone, String message) {
        String normalized = normaliserTelephone(telephone);
        if (!normalized.matches("^\\+?[0-9]{8,15}$")) {
            throw new IllegalArgumentException(message);
        }
    }

    private void validerEmail(String email) {
        String normalized = email == null ? "" : email.trim();
        if (!normalized.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Format email invalide.");
        }
    }

    private void validerMotDePasse(String motDePasse) {
        if (motDePasse == null || !motDePasse.matches("^(?=.*[A-Z])(?=.*[0-9]).{8,}$")) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères, 1 majuscule et 1 chiffre.");
        }
    }

    private String normaliserTelephone(String telephone) {
        if (telephone == null) return "";
        return telephone.replaceAll("\\s+", "").trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    @Override
    public TransfertResponse updateTransfert(Long id, UpdateTransfertRequest request) {
        Transfert transfert = transfertRepository.findById(id)
                .orElseThrow(() -> new TransfertNotFoundException("Transfert introuvable"));

        if (transfert.getStatut() == StatutTransfert.PAYE) {
            throw new RuntimeException("Impossible de modifier un transfert deja paye");
        }
        if (transfert.getStatut() == StatutTransfert.ANNULE) {
            throw new RuntimeException("Impossible de modifier un transfert annule");
        }

        if (request.getMontant() != null) {
            if (request.getMontant().compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Montant invalide");
            }
            BigDecimal frais = request.getMontant().multiply(BigDecimal.valueOf(0.05));
            BigDecimal montantRecu = request.getMontant().subtract(frais);
            transfert.setMontantEnvoye(request.getMontant());
            transfert.setFrais(frais);
            transfert.setMontantRecu(montantRecu);
        }

        Beneficiaire beneficiaire = transfert.getBeneficiaire();
        if (beneficiaire != null) {
            if (request.getNomBeneficiaire() != null)
                beneficiaire.setNom(request.getNomBeneficiaire());
            if (request.getPrenomBeneficiaire() != null)
                beneficiaire.setPrenom(request.getPrenomBeneficiaire());
            if (request.getTelephoneBeneficiaire() != null)
                beneficiaire.setTelephone(request.getTelephoneBeneficiaire());
            if (request.getPaysBeneficiaire() != null)
                beneficiaire.setPays(request.getPaysBeneficiaire());
            beneficiaireRepository.save(beneficiaire);
        }

        transfert = transfertRepository.save(transfert);
        return TransfertConverter.toResponse(transfert);
    }

    @Override
    public TransfertResponse payerTransfert(PaiementRequest request) {
        Transfert transfert = transfertRepository
                .findByCodeRetrait(request.getCodeRetrait())
                .orElseThrow(() -> new TransfertNotFoundException("Transfert introuvable"));

        if (transfert.getStatut() == StatutTransfert.PAYE) {
            throw new RuntimeException("Transfert déjà payé");
        }

        transfert.setStatut(StatutTransfert.PAYE);
        transfert.setPayeLe(LocalDateTime.now());
        transfert.setAgenceRetrait(null); // TODO: brancher agenceRetraitId
        transfert.setTypePieceBeneficiaire(request.getTypePieceBeneficiaire());
        transfert.setNumeroPieceBeneficiaire(request.getNumeroPieceBeneficiaire());

        transfert = transfertRepository.save(transfert);
        return TransfertConverter.toResponse(transfert);
    }

    @Override
    public TransfertResponse annulerTransfert(Long id) {
        Transfert transfert = transfertRepository.findById(id)
                .orElseThrow(() -> new TransfertNotFoundException("Transfert introuvable"));

        transfert.setStatut(StatutTransfert.ANNULE);
        transfert = transfertRepository.save(transfert);
        return TransfertConverter.toResponse(transfert);
    }

    // Je n'ai pas implémenté DELETE /api/transferts/{id} car les transactions doivent rester toujours traçables.
    // À la place, j'ai créé un endpoint d'annulation de transaction.
}
