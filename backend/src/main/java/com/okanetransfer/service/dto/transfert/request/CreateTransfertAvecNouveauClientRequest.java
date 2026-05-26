package com.okanetransfer.service.dto.transfert.request;

import com.okanetransfer.service.dto.user.request.PieceIdentiteRequest;

import java.math.BigDecimal;

public class CreateTransfertAvecNouveauClientRequest {

    private NouveauClientRequest nouveauClient;
    private PieceIdentiteRequest pieceIdentite;

    private Long agentId;
    private Long agenceEnvoiId;
    private Long corridorId;
    private Long grilleTarifaireId;

    private String nomBeneficiaire;
    private String prenomBeneficiaire;
    private String telephoneBeneficiaire;
    private String paysBeneficiaire;
    private BigDecimal montant;

    public NouveauClientRequest getNouveauClient() { return nouveauClient; }
    public void setNouveauClient(NouveauClientRequest nouveauClient) { this.nouveauClient = nouveauClient; }

    public PieceIdentiteRequest getPieceIdentite() { return pieceIdentite; }
    public void setPieceIdentite(PieceIdentiteRequest pieceIdentite) { this.pieceIdentite = pieceIdentite; }

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public Long getAgenceEnvoiId() { return agenceEnvoiId; }
    public void setAgenceEnvoiId(Long agenceEnvoiId) { this.agenceEnvoiId = agenceEnvoiId; }

    public Long getCorridorId() { return corridorId; }
    public void setCorridorId(Long corridorId) { this.corridorId = corridorId; }

    public Long getGrilleTarifaireId() { return grilleTarifaireId; }
    public void setGrilleTarifaireId(Long grilleTarifaireId) { this.grilleTarifaireId = grilleTarifaireId; }

    public String getNomBeneficiaire() { return nomBeneficiaire; }
    public void setNomBeneficiaire(String nomBeneficiaire) { this.nomBeneficiaire = nomBeneficiaire; }

    public String getPrenomBeneficiaire() { return prenomBeneficiaire; }
    public void setPrenomBeneficiaire(String prenomBeneficiaire) { this.prenomBeneficiaire = prenomBeneficiaire; }

    public String getTelephoneBeneficiaire() { return telephoneBeneficiaire; }
    public void setTelephoneBeneficiaire(String telephoneBeneficiaire) { this.telephoneBeneficiaire = telephoneBeneficiaire; }

    public String getPaysBeneficiaire() { return paysBeneficiaire; }
    public void setPaysBeneficiaire(String paysBeneficiaire) { this.paysBeneficiaire = paysBeneficiaire; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public static class NouveauClientRequest {
        private String nom;
        private String prenom;
        private String telephone;
        private String pays;

        public String getNom() { return nom; }
        public void setNom(String nom) { this.nom = nom; }

        public String getPrenom() { return prenom; }
        public void setPrenom(String prenom) { this.prenom = prenom; }

        public String getTelephone() { return telephone; }
        public void setTelephone(String telephone) { this.telephone = telephone; }

        public String getPays() { return pays; }
        public void setPays(String pays) { this.pays = pays; }
    }
}
