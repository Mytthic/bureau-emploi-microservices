<#macro content>
<#-- Keycloak shows this under the form of every page. -->
<#if pageId == "login">
  <p class="be-signup">New to Bureau Emploi? <a href="${properties.websiteUrl}/account/register">Create an account</a></p>
</#if>
<#if !isAppInitiatedAction??>
  <p class="be-back"><a href="${properties.websiteUrl}/"><span class="be-icon" aria-hidden="true">arrow_back</span>Back to the website</a></p>
</#if>

<#-- The coloured panel on the left (placed by the CSS, hidden on small screens) -->
<aside class="be-panel">
  <a class="be-brand" href="${properties.websiteUrl}/">
    <span class="be-brand__logo be-icon" aria-hidden="true">work_history</span>Bureau Emploi
  </a>
  <div>
    <p class="be-panel__title">Your next step starts here</p>
    <p class="be-panel__text">Candidates, companies, trainers and mediation agents, all in one place.</p>
    <ul>
      <li><span class="be-icon" aria-hidden="true">work</span>Find a job and follow your applications</li>
      <li><span class="be-icon" aria-hidden="true">groups</span>Recruit the right candidates</li>
      <li><span class="be-icon" aria-hidden="true">school</span>Follow trainings and earn certificates</li>
      <li><span class="be-icon" aria-hidden="true">verified_user</span>Trust companies with real reviews</li>
    </ul>
  </div>
  <p class="be-panel__end">The employment office platform</p>
</aside>
</#macro>
