IncidenciasApp

App Andorid (Java + XML) que consume la API IncidenciaApi

Requisitos para la ejcucion 
* Windows con .NET  SDK, SQL Server (o LocalDB) y dotnet-ef.
* Android Studio y en celular con depuracion USB (o un emluador).
* Git.

Pasos para la ejecucion

1. Ejecutar la Api
   En Powershell ejecuta: git clone https://github.com/Paulethe/IncidenciaAPI.git
                          cd IncidenciaAPI
   
   1. En Api/appsettings.json cambia el valor de DefaultConnection por el de tu SQL Server.
      ejemplo: "DefaultConnection": "Server=localhost;Database=IncidenciasDb;Trusted_Connection=True;TrustServerCertificate=True;"
      
   2. Crea la base de datos:
      Abre la terminal dentro de Visual Code y ejecuta este comando: dotnet ef database update --project Infrastructure --startup-project Api

   3. Inicia la API y dejala abierta:
      En la terminal ejecuta: dotnet run --project Api
      Debe aparecer Now listening on: http://localhost:5286

   4. Comprueba la ejecucion en el navegador
      http://localhost:5286/api/departamentos : debe mostrar un JSON

3. Ejecutar la App
   Abre Powershell y ejecuta: git clone https://github.com/darwingonzales1999-design/IncidenciasApp.git

   1. En Android Studio: File → Open eleige la carpeta IncidenciasApp y espera el Sync de Gradle.
   2. Verifica que BASE_URL en app/build.gradle.kts sea http://localhost:5286/.
   3. Abre Powershell para conectar el celular por USB y enlaza el puerto con la PC (repitelo cada vez que reconectas el cable):
      & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:5286 tcp:5286
    
