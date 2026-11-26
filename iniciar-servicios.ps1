# ---------------------------------------------------------------------------
# Levanta los 11 microservicios de VentaRápida en segundo plano.
# Uso:  .\iniciar-servicios.ps1
# Los registros quedan en la carpeta logs\.
# ---------------------------------------------------------------------------

$raiz = $PSScriptRoot

# Puerto oficial de cada servicio (ver README del backend).
$servicios = @(
  @{ nombre = 'service-auth';          puerto = 4428 },
  @{ nombre = 'service-catalogo';      puerto = 4419 },
  @{ nombre = 'service-cliente';       puerto = 4420 },
  @{ nombre = 'service-inventario';    puerto = 4421 },
  @{ nombre = 'service-ventas';        puerto = 4422 },
  @{ nombre = 'service-pagos';         puerto = 4423 },
  @{ nombre = 'service-facturacion';   puerto = 4426 },
  @{ nombre = 'service_proveedores';   puerto = 4427 },
  @{ nombre = 'service-reportes';      puerto = 4429 },
  @{ nombre = 'service-notificacion';  puerto = 4430 },
  @{ nombre = 'api-gateway';           puerto = 4425 }
)

$carpetaLogs = Join-Path $raiz 'logs'
New-Item -ItemType Directory -Force -Path $carpetaLogs | Out-Null

foreach ($servicio in $servicios) {
  $carpeta = Join-Path $raiz $servicio.nombre
  $jar = Get-ChildItem (Join-Path $carpeta 'target') -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch 'sources|javadoc|original' } |
    Select-Object -First 1

  if (-not $jar) {
    Write-Output ("SIN JAR   " + $servicio.nombre)
    continue
  }

  $log = Join-Path $carpetaLogs ($servicio.nombre + '.log')
  $err = Join-Path $carpetaLogs ($servicio.nombre + '.err.log')

  Start-Process -FilePath 'java' `
    -ArgumentList @('-Xmx512m', '-jar', $jar.FullName) `
    -WorkingDirectory $carpeta `
    -WindowStyle Hidden `
    -RedirectStandardOutput $log `
    -RedirectStandardError $err | Out-Null

  Write-Output ("lanzado   {0,-24} puerto {1}" -f $servicio.nombre, $servicio.puerto)
}

Write-Output ''
Write-Output 'Esperando 40 segundos a que arranquen...'
Start-Sleep -Seconds 40

Write-Output ''
Write-Output 'Estado de los puertos:'
foreach ($servicio in $servicios) {
  $escucha = Get-NetTCPConnection -LocalPort $servicio.puerto -State Listen -ErrorAction SilentlyContinue
  $estado = if ($escucha) { 'ESCUCHANDO' } else { 'no responde' }
  Write-Output ("  {0,-24} {1}  {2}" -f $servicio.nombre, $servicio.puerto, $estado)
}
