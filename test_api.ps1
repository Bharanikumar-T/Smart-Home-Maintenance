# Smart Home Maintenance System - API Verification Script (Homeowner & Technician Claim Flow)
$ErrorActionPreference = "Stop"

$baseUrl = "http://localhost:8080/api"

$uniqueId = $((Get-Date).Ticks)
$hoUsername = "ho_test_$uniqueId"
$techUsername = "tech_test_$uniqueId"

Write-Host "=============================================" -ForegroundColor Cyan
Write-Host "Starting Dual-Role Homeowner + Technician Claim API Validation" -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Cyan

# Helper function for JSON requests
function Invoke-Post {
    param([string]$url, $body, [string]$token = $null)
    $headers = @{"Content-Type" = "application/json"}
    if ($token) {
        $headers.Add("Authorization", "Bearer $token")
    }
    $json = $body | ConvertTo-Json -Depth 5
    return Invoke-RestMethod -Uri $url -Method Post -Headers $headers -Body $json
}

function Invoke-Get {
    param([string]$url, [string]$token)
    $headers = @{"Authorization" = "Bearer $token"}
    return Invoke-RestMethod -Uri $url -Method Get -Headers $headers
}

function Invoke-Put {
    param([string]$url, $body, [string]$token)
    $headers = @{
        "Content-Type" = "application/json"
        "Authorization" = "Bearer $token"
    }
    $json = $body | ConvertTo-Json -Depth 5
    return Invoke-RestMethod -Uri $url -Method Put -Headers $headers -Body $json
}

# 1. Register and login homeowner
Write-Host "`n[1/8] Registering & logging in homeowner ($hoUsername)..." -ForegroundColor Yellow
$hoReg = Invoke-Post "$baseUrl/auth/register" @{ username = $hoUsername; email = "$hoUsername@smarthome.com"; password = "password123"; role = "HOMEOWNER" }
$hoLogin = Invoke-Post "$baseUrl/auth/login" @{ username = $hoUsername; password = "password123" }
$hoToken = $hoLogin.token
Write-Host "Homeowner logged in! Token: $hoToken" -ForegroundColor Green

# 2. Register and login technician
Write-Host "`n[2/8] Registering & logging in technician ($techUsername)..." -ForegroundColor Yellow
$techReg = Invoke-Post "$baseUrl/auth/register" @{ username = $techUsername; email = "$techUsername@smarthome.com"; password = "password123"; role = "TECHNICIAN" }
$techLogin = Invoke-Post "$baseUrl/auth/login" @{ username = $techUsername; password = "password123" }
$techToken = $techLogin.token
$techUserId = $techLogin.id
Write-Host "Technician logged in! ID: $techUserId, Token: $techToken" -ForegroundColor Green

# 3. Homeowner adds an appliance
Write-Host "`n[3/8] Homeowner adding an appliance..." -ForegroundColor Yellow
$appliance = Invoke-Post "$baseUrl/homeowner/appliances" @{
    name = "Living Room AC"
    brand = "LG"
    type = "Air Conditioner"
    serialNumber = "SN-LG-AC-881"
} -token $hoToken
$appId = $appliance.id
Write-Host "Appliance added: $appId" -ForegroundColor Green

# 4. Homeowner creates booking (Should start as PENDING and unassigned)
Write-Host "`n[4/8] Homeowner creating booking..." -ForegroundColor Yellow
$booking = Invoke-Post "$baseUrl/homeowner/bookings" @{
    applianceId = $appId
    technicianType = "AC Service Technician"
    preferredDateTime = "2026-08-10 11:00 AM"
    description = "Seasonal cooling maintenance and compressor check."
    location = "1st Floor Living Room"
} -token $hoToken
$bookingId = $booking.id
Write-Host "Booking created! ID = $bookingId, Status = $($booking.status), Tech ID = $($booking.technicianId)" -ForegroundColor Green

if ($booking.status -ne "PENDING" -or $booking.technicianId -ne $null) {
    throw "Expected booking to be PENDING and unassigned!"
}

# 5. Technician checks available tasks and accepts this booking
Write-Host "`n[5/8] Technician claiming task..." -ForegroundColor Yellow
$avail = Invoke-Get "$baseUrl/technician/bookings/available" -token $techToken
Write-Host "Available bookings in pool: $($avail.Count)" -ForegroundColor Green
$match = $avail | Where-Object { $_.id -eq $bookingId }
if ($null -eq $match) {
    throw "Could not find our booking in the available jobs pool!"
}
if ($match.location -ne "1st Floor Living Room") {
    throw "Location mismatch! Expected '1st Floor Living Room', found '$($match.location)'"
}

$acceptResponse = Invoke-Put "$baseUrl/technician/bookings/$bookingId/accept" $null -token $techToken
Write-Host "Booking accepted successfully! Status = $($acceptResponse.status), Assigned Tech = $($acceptResponse.technicianId)" -ForegroundColor Green

if ($acceptResponse.status -ne "ACCEPTED" -or $acceptResponse.technicianId -ne $techUserId) {
    throw "Acceptance mapping validation failed!"
}

# 6. Technician starts work (IN_PROGRESS status)
Write-Host "`n[6/8] Technician starting work..." -ForegroundColor Yellow
$startResponse = Invoke-Put "$baseUrl/technician/bookings/$bookingId/status" @{ status = "IN_PROGRESS" } -token $techToken
Write-Host "Booking status updated: $($startResponse.status)" -ForegroundColor Green

# Verify appliance status is now UNDER_MAINTENANCE
$appCheck = Invoke-Get "$baseUrl/homeowner/appliances" -token $hoToken
$matchedApp = $appCheck | Where-Object { $_.id -eq $appId }
Write-Host "Appliance status: $($matchedApp.status)" -ForegroundColor Green
if ($matchedApp.status -ne "UNDER_MAINTENANCE") {
    throw "Expected appliance to be UNDER_MAINTENANCE, found $($matchedApp.status)"
}

# 7. Technician completes and resolves task
Write-Host "`n[7/8] Technician completing task with remarks and cost..." -ForegroundColor Yellow
$completeResponse = Invoke-Put "$baseUrl/technician/bookings/$bookingId/status" @{
    status = "COMPLETED"
    repairCost = 2500.00
    serviceRemarks = "Cleaned condenser and cooling coils, refilled refrigerant. Checked air filter."
} -token $techToken
Write-Host "Completion response: $($completeResponse.message)" -ForegroundColor Green

# 8. Verify homeowner history logs and activity logs
Write-Host "`n[8/8] Verifying history and activity logs..." -ForegroundColor Yellow
$history = Invoke-Get "$baseUrl/homeowner/history" -token $hoToken
$matchedHist = $history | Where-Object { $_.applianceId -eq $appId }
Write-Host "History details:" -ForegroundColor Cyan
Write-Host " - Date: $($matchedHist.serviceDate)" -ForegroundColor DarkCyan
Write-Host " - Remarks: $($matchedHist.serviceRemarks)" -ForegroundColor DarkCyan
Write-Host " - Repair Cost: ₹ $($matchedHist.repairCost)" -ForegroundColor DarkCyan
Write-Host " - Tech Name: $($matchedHist.technicianName)" -ForegroundColor DarkCyan

if ($matchedHist.repairCost -ne 2500.00 -or $matchedHist.technicianName -ne $techUsername) {
    throw "History details verification failed!"
}

# Verify completed service shows in technician history count
$techHistory = Invoke-Get "$baseUrl/technician/history" -token $techToken
Write-Host "`nTechnician history logs count: $($techHistory.Count)" -ForegroundColor Cyan
if ($techHistory.Count -ne 1) {
    throw "Expected exactly 1 completed job in technician history, found $($techHistory.Count)"
}

# Verify completed service shows in homeowner reminders
$reminders = Invoke-Get "$baseUrl/homeowner/reminders" -token $hoToken
Write-Host "`nHomeowner reminders/notifications:" -ForegroundColor Cyan
foreach ($rem in $reminders) {
    Write-Host " - $rem" -ForegroundColor DarkCyan
}
$matchRem = $reminders | Where-Object { $_ -like "*Service for 'Living Room AC' was successfully completed*" }
if ($null -eq $matchRem) {
    throw "Expected completed service notification in reminders, found none!"
}

# Check homeowner activity log
$hoActivities = Invoke-Get "$baseUrl/profile/activities" -token $hoToken
Write-Host "`nHomeowner activity logs:" -ForegroundColor Cyan
foreach ($act in $hoActivities) {
    Write-Host " - $($act.activityText)" -ForegroundColor DarkCyan
}

# Check technician activity log
$techActivities = Invoke-Get "$baseUrl/profile/activities" -token $techToken
Write-Host "`nTechnician activity logs:" -ForegroundColor Cyan
foreach ($act in $techActivities) {
    Write-Host " - $($act.activityText)" -ForegroundColor DarkCyan
}

Write-Host "`n=================================================" -ForegroundColor Green
Write-Host "TECHNICIAN CLAIM WORKFLOW VALIDATION SUCCESSFUL!" -ForegroundColor Green
Write-Host "=================================================" -ForegroundColor Green
