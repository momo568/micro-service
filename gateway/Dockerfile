# ------------------------------------------------------------
# L'HISTOIRE : on met la Gateway dans une boîte, prête à marcher sur n'importe quel PC.
#   Etape 1 : on cuisine (Maven compile le code)
#   Etape 2 : on garde seulement le plat fini (le .jar)
# ------------------------------------------------------------
# Etape 1 : compilation avec Maven (Java 21)
# Image avec Maven et Java 21 : sert à compiler
FROM maven:3.9-eclipse-temurin-21 AS build
# Le dossier de travail dans la boîte
WORKDIR /app
# Copie la liste des dépendances
COPY pom.xml .
# Télécharge les dépendances
RUN mvn -B dependency:go-offline
# Copie le code
COPY src ./src
# Fabrique le .jar (sans relancer les tests)
RUN mvn -B package -DskipTests

# Etape 2 : image finale legere
# Petite image avec Java seulement
FROM eclipse-temurin:21-jre-alpine
# Le dossier de travail
WORKDIR /app
# Prend le .jar fabriqué à l'étape 1
COPY --from=build /app/target/*.jar app.jar
# Le port de la Gateway
EXPOSE 8080
# La commande de démarrage
ENTRYPOINT ["java", "-jar", "app.jar"]
