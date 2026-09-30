# Helper local : force JDK 21 pour cette session, puis delegue au Maven Wrapper.
# Adaptez JAVA_HOME a votre poste (ou utilisez directement .\mvnw.cmd si JDK 21 est deja le JDK par defaut).
$env:JAVA_HOME = "C:\Users\Ange-PavelIshimwe\.jdks\ms-21.0.11"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

& "$PSScriptRoot\mvnw.cmd" @args
exit $LASTEXITCODE
