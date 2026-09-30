# Force JAVA_HOME vers JDK 21 pour cette session seulement
$env:JAVA_HOME = "C:\Users\Ange-PavelIshimwe\.jdks\ms-21.0.11"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Exécute Maven avec les arguments passés
& mvn @args